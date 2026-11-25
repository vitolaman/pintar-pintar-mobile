package com.getmobilestack.kmp.pintar.certificate

/**
 * QR code encoder for the certificate's verification link, so no third-party QR service sees the learner's
 * profile link. Byte mode with error correction level L (the fewest modules, as the web draws it) for versions
 * 1-10, which hold up to 271 bytes. Follows ISO/IEC 18004 as laid out in Project Nayuki's QR Code generator
 * (MIT), including the mask choice by penalty score.
 */
class QrCode private constructor(val size: Int, private val modules: Array<BooleanArray>) {
    fun isDark(x: Int, y: Int): Boolean = modules[y][x]

    companion object {
        fun encode(text: String): QrCode {
            val data = text.encodeToByteArray()
            val version = (1..MAX_VERSION).firstOrNull { dataCapacityBits(it) >= headerBits(it) + data.size * 8 }
                ?: throw IllegalArgumentException("Text too long for a QR code")
            val bits = BitBuffer()
            bits.append(0b0100, 4)
            bits.append(data.size, if (version <= 9) 8 else 16)
            data.forEach { bits.append(it.toInt() and 0xFF, 8) }
            val capacity = dataCapacityBits(version)
            bits.append(0, minOf(4, capacity - bits.size))
            bits.append(0, (8 - bits.size % 8) % 8)
            var pad = 0xEC
            while (bits.size < capacity) { bits.append(pad, 8); pad = pad xor 0xEC xor 0x11 }
            val codewords = ByteArray(bits.size / 8) { i -> (0 until 8).fold(0) { acc, b -> (acc shl 1) or bits[i * 8 + b] }.toByte() }
            return Builder(version).build(addEccAndInterleave(version, codewords))
        }

        private const val MAX_VERSION = 10
        // Error correction level L, versions 1-10.
        private val ECC_PER_BLOCK = intArrayOf(7, 10, 15, 20, 26, 18, 20, 24, 30, 18)
        private val BLOCKS = intArrayOf(1, 1, 1, 1, 1, 2, 2, 2, 2, 4)
        private const val FORMAT_LEVEL_L = 1

        private fun headerBits(version: Int) = 4 + if (version <= 9) 8 else 16

        internal fun rawDataModules(version: Int): Int {
            var result = (16 * version + 128) * version + 64
            if (version >= 2) {
                val align = version / 7 + 2
                result -= (25 * align - 10) * align - 55
                if (version >= 7) result -= 36
            }
            return result
        }

        private fun dataCapacityBits(version: Int) =
            (rawDataModules(version) / 8 - ECC_PER_BLOCK[version - 1] * BLOCKS[version - 1]) * 8

        private fun addEccAndInterleave(version: Int, data: ByteArray): ByteArray {
            val blocksCount = BLOCKS[version - 1]
            val eccLength = ECC_PER_BLOCK[version - 1]
            val rawCodewords = rawDataModules(version) / 8
            val shortBlocks = blocksCount - rawCodewords % blocksCount
            val shortLength = rawCodewords / blocksCount
            val divisor = reedSolomonDivisor(eccLength)
            val blocks = ArrayList<ByteArray>()
            var offset = 0
            for (i in 0 until blocksCount) {
                val dataLength = shortLength - eccLength + if (i < shortBlocks) 0 else 1
                val block = data.copyOfRange(offset, offset + dataLength)
                offset += dataLength
                val ecc = reedSolomonRemainder(block, divisor)
                // Short blocks get a placeholder byte so every block has the same layout when interleaving.
                blocks += if (i < shortBlocks) block + byteArrayOf(0) + ecc else block + ecc
            }
            val result = ByteArray(rawCodewords)
            var k = 0
            for (i in 0 until blocks[0].size) {
                for (j in blocks.indices) {
                    if (i != shortLength - eccLength || j >= shortBlocks) result[k++] = blocks[j][i]
                }
            }
            return result
        }

        private fun reedSolomonDivisor(degree: Int): ByteArray {
            val result = ByteArray(degree).also { it[degree - 1] = 1 }
            var root = 1
            repeat(degree) {
                for (j in result.indices) {
                    result[j] = multiply(result[j].toInt() and 0xFF, root).toByte()
                    if (j + 1 < result.size) result[j] = (result[j].toInt() xor result[j + 1].toInt()).toByte()
                }
                root = multiply(root, 0x02)
            }
            return result
        }

        private fun reedSolomonRemainder(data: ByteArray, divisor: ByteArray): ByteArray {
            val result = ByteArray(divisor.size)
            for (b in data) {
                val factor = (b.toInt() xor result[0].toInt()) and 0xFF
                for (i in 0 until result.size - 1) result[i] = result[i + 1]
                result[result.size - 1] = 0
                for (i in result.indices) result[i] = (result[i].toInt() xor multiply(divisor[i].toInt() and 0xFF, factor)).toByte()
            }
            return result
        }

        private fun multiply(x: Int, y: Int): Int {
            var z = 0
            for (i in 7 downTo 0) {
                z = (z shl 1) xor ((z ushr 7) * 0x11D)
                z = z xor (((y ushr i) and 1) * x)
            }
            return z
        }
    }

    private class BitBuffer {
        private val bits = ArrayList<Int>()
        val size get() = bits.size
        operator fun get(index: Int) = bits[index]
        fun append(value: Int, length: Int) { for (i in length - 1 downTo 0) bits += (value ushr i) and 1 }
    }

    private class Builder(private val version: Int) {
        val size = version * 4 + 17
        val modules = Array(size) { BooleanArray(size) }
        val function = Array(size) { BooleanArray(size) }

        fun build(codewords: ByteArray): QrCode {
            drawFunctionPatterns()
            drawCodewords(codewords)
            var bestMask = 0
            var bestPenalty = Int.MAX_VALUE
            for (mask in 0 until 8) {
                applyMask(mask)
                drawFormatBits(mask)
                val penalty = penaltyScore()
                if (penalty < bestPenalty) { bestPenalty = penalty; bestMask = mask }
                applyMask(mask)
            }
            applyMask(bestMask)
            drawFormatBits(bestMask)
            return QrCode(size, modules)
        }

        private fun set(x: Int, y: Int, dark: Boolean) { modules[y][x] = dark; function[y][x] = true }

        private fun drawFunctionPatterns() {
            for (i in 0 until size) { set(6, i, i % 2 == 0); set(i, 6, i % 2 == 0) }
            finder(3, 3); finder(size - 4, 3); finder(3, size - 4)
            val positions = alignmentPositions()
            for (i in positions.indices) for (j in positions.indices) {
                val corner = (i == 0 && j == 0) || (i == 0 && j == positions.size - 1) || (i == positions.size - 1 && j == 0)
                if (!corner) alignment(positions[i], positions[j])
            }
            drawFormatBits(0)
            drawVersion()
        }

        private fun finder(x: Int, y: Int) {
            for (dy in -4..4) for (dx in -4..4) {
                val distance = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                val xx = x + dx; val yy = y + dy
                if (xx in 0 until size && yy in 0 until size) set(xx, yy, distance != 2 && distance != 4)
            }
        }

        private fun alignment(x: Int, y: Int) {
            for (dy in -2..2) for (dx in -2..2) set(x + dx, y + dy, maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy)) != 1)
        }

        private fun alignmentPositions(): IntArray {
            if (version == 1) return IntArray(0)
            val count = version / 7 + 2
            val step = (version * 8 + count * 3 + 5) / (count * 4 - 4) * 2
            val result = IntArray(count)
            result[0] = 6
            var position = size - 7
            for (i in count - 1 downTo 1) { result[i] = position; position -= step }
            return result
        }

        private fun drawFormatBits(mask: Int) {
            val data = FORMAT_LEVEL_L shl 3 or mask
            var remainder = data
            repeat(10) { remainder = (remainder shl 1) xor ((remainder ushr 9) * 0x537) }
            val bits = (data shl 10 or remainder) xor 0x5412
            fun bit(i: Int) = (bits ushr i) and 1 != 0
            for (i in 0..5) set(8, i, bit(i))
            set(8, 7, bit(6)); set(8, 8, bit(7)); set(7, 8, bit(8))
            for (i in 9 until 15) set(14 - i, 8, bit(i))
            for (i in 0 until 8) set(size - 1 - i, 8, bit(i))
            for (i in 8 until 15) set(8, size - 15 + i, bit(i))
            set(8, size - 8, true)
        }

        private fun drawVersion() {
            if (version < 7) return
            var remainder = version
            repeat(12) { remainder = (remainder shl 1) xor ((remainder ushr 11) * 0x1F25) }
            val bits = version shl 12 or remainder
            for (i in 0 until 18) {
                val dark = (bits ushr i) and 1 != 0
                val a = size - 11 + i % 3
                val b = i / 3
                set(a, b, dark); set(b, a, dark)
            }
        }

        private fun drawCodewords(data: ByteArray) {
            var i = 0
            var right = size - 1
            while (right >= 1) {
                if (right == 6) right = 5
                for (vertical in 0 until size) for (j in 0..1) {
                    val x = right - j
                    val upward = (right + 1) and 2 == 0
                    val y = if (upward) size - 1 - vertical else vertical
                    if (!function[y][x] && i < data.size * 8) {
                        modules[y][x] = (data[i ushr 3].toInt() ushr (7 - (i and 7))) and 1 != 0
                        i++
                    }
                }
                right -= 2
            }
        }

        private fun applyMask(mask: Int) {
            for (y in 0 until size) for (x in 0 until size) {
                val invert = when (mask) {
                    0 -> (x + y) % 2 == 0
                    1 -> y % 2 == 0
                    2 -> x % 3 == 0
                    3 -> (x + y) % 3 == 0
                    4 -> (x / 3 + y / 2) % 2 == 0
                    5 -> x * y % 2 + x * y % 3 == 0
                    6 -> (x * y % 2 + x * y % 3) % 2 == 0
                    else -> ((x + y) % 2 + x * y % 3) % 2 == 0
                }
                if (invert && !function[y][x]) modules[y][x] = !modules[y][x]
            }
        }

        private fun penaltyScore(): Int {
            var result = 0
            for (y in 0 until size) result += linePenalty { modules[y][it] }
            for (x in 0 until size) result += linePenalty { modules[it][x] }
            for (y in 0 until size - 1) for (x in 0 until size - 1) {
                val c = modules[y][x]
                if (c == modules[y][x + 1] && c == modules[y + 1][x] && c == modules[y + 1][x + 1]) result += 3
            }
            val dark = modules.sumOf { row -> row.count { it } }
            val total = size * size
            val k = (kotlin.math.abs(dark * 20 - total * 10) + total - 1) / total - 1
            return result + k * 10
        }

        // Runs of five or more same-coloured modules, and finder-like 1:1:3:1:1 patterns with light borders.
        private fun linePenalty(at: (Int) -> Boolean): Int {
            var result = 0
            var runColor = false
            var run = 0
            val history = IntArray(7)
            fun push(length: Int) {
                var current = length
                if (history[0] == 0) current += size
                for (i in history.size - 1 downTo 1) history[i] = history[i - 1]
                history[0] = current
            }
            fun finderLike(): Int {
                val n = history[1]
                val core = n > 0 && history[2] == n && history[3] == n * 3 && history[4] == n && history[5] == n
                return (if (core && history[0] >= n * 4 && history[6] >= n) 1 else 0) +
                    (if (core && history[6] >= n * 4 && history[0] >= n) 1 else 0)
            }
            for (i in 0 until size) {
                if (at(i) == runColor) {
                    run++
                    if (run == 5) result += 3 else if (run > 5) result++
                } else {
                    push(run)
                    if (!runColor) result += finderLike() * 40
                    runColor = at(i)
                    run = 1
                }
            }
            // Terminate the line as if it continued with light modules beyond the edge.
            if (runColor) { push(run); run = 0 }
            run += size
            push(run)
            result += finderLike() * 40
            return result
        }
    }
}
