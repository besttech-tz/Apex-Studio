package com.example.system

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

data class DecodedGifAnimation(
    val frames: List<ImageBitmap>,
    val frameDelaysMs: IntArray,
    val nativeWidth: Int,
    val nativeHeight: Int
)

/**
 * Pure-Kotlin, zero-native-dependency GIF89a Coalescing Multi-Frame Decoder.
 *
 * Why custom coalescing instead of `android.graphics.Movie` or `Animatable`:
 * 1. `Movie` is deprecated since API 28 and can drop delta sub-frame disposal on newer Skia builds.
 * 2. `AnimatedImageDrawable` runs an unthrottled main-looper `Animatable` that cannot lock to our
 *    rep-counter `cycleProgress` or pause cleanly mid-rep, and blocks Robolectric `waitForIdle()`.
 * 3. Every frame in `omercotkd/exercises-gifs` (`360x360`, 12 frames) uses delta sub-rectangles
 *    (e.g. `166x341+97+10`); coalescing onto a pure `#FFFFFF` canvas and refining to `480x480`
 *    (`RGB_565`) produces crisp 480p full-body motion frames with zero box edges and 60fps sync.
 */
object Gif89aFrameDecoder {

    private const val MAX_LZW_BITS = 12
    private const val MAX_STACK_SIZE = 1 shl MAX_LZW_BITS // 4096
    private const val PURE_WHITE_ARGB = -0x1 // 0xFFFFFFFF

    data class RawGifFrame(
        val pixels: IntArray,
        val delayMs: Int,
        val width: Int,
        val height: Int
    )

    fun decodeToImageBitmaps(
        bytes: ByteArray,
        targetSizePx: Int = ExerciseAnimationMediaResolver.HD_POSE_RENDER_PX
    ): DecodedGifAnimation? {
        val rawFrames = decodeRawFrames(bytes)
        if (rawFrames.isEmpty()) return null

        val nativeW = rawFrames.first().width
        val nativeH = rawFrames.first().height
        val bitmaps = ArrayList<ImageBitmap>(rawFrames.size)
        val delays = IntArray(rawFrames.size)
        var scratchPixels: IntArray? = null

        for (i in rawFrames.indices) {
            val rf = rawFrames[i]
            delays[i] = rf.delayMs
            val refinedPixels = if (rf.width >= 64 && rf.height >= 64) {
                val buf = if (scratchPixels != null && scratchPixels.size == rf.pixels.size) {
                    scratchPixels
                } else {
                    IntArray(rf.pixels.size).also { scratchPixels = it }
                }
                smoothPaletteDitherPreservingContours(
                    src = rf.pixels,
                    dst = buf,
                    width = rf.width,
                    height = rf.height
                )
                buf
            } else {
                rf.pixels
            }

            val srcBmp = Bitmap.createBitmap(refinedPixels, rf.width, rf.height, Bitmap.Config.ARGB_8888)
            val finalBmp = if (targetSizePx > 0 && (rf.width != targetSizePx || rf.height != targetSizePx)) {
                val scaled = Bitmap.createScaledBitmap(srcBmp, targetSizePx, targetSizePx, true)
                if (scaled !== srcBmp) {
                    srcBmp.recycle()
                }
                scaled
            } else {
                srcBmp
            }
            bitmaps.add(finalBmp.asImageBitmap())
        }

        return DecodedGifAnimation(
            frames = bitmaps,
            frameDelaysMs = delays,
            nativeWidth = nativeW,
            nativeHeight = nativeH
        )
    }

    /**
     * Removes 8-bit GIF palette dithering dots across skin, muscle highlights, and gym equipment
     * while keeping dark anatomical ink contours and pure `#FFFFFF` studio white 100% razor-sharp.
     */
    private fun smoothPaletteDitherPreservingContours(
        src: IntArray,
        dst: IntArray,
        width: Int,
        height: Int
    ) {
        System.arraycopy(src, 0, dst, 0, src.size)
        val maxY = height - 1
        val maxX = width - 1
        val colorSimilarityThreshold = 44

        for (y in 1 until maxY) {
            val rowOffset = y * width
            val prevRow = rowOffset - width
            val nextRow = rowOffset + width
            for (x in 1 until maxX) {
                val idx = rowOffset + x
                val center = src[idx]
                if (center == PURE_WHITE_ARGB) continue

                val cr = (center ushr 16) and 0xFF
                val cg = (center ushr 8) and 0xFF
                val cb = center and 0xFF

                // Keep crisp dark outline ink untouched so silhouettes never soften
                if (cr < 52 && cg < 52 && cb < 58) continue

                var sumR = cr * 4
                var sumG = cg * 4
                var sumB = cb * 4
                var weight = 4

                fun accumulateNeighbor(nIdx: Int, w: Int) {
                    val nc = src[nIdx]
                    if (nc == PURE_WHITE_ARGB) return
                    val nr = (nc ushr 16) and 0xFF
                    val ng = (nc ushr 8) and 0xFF
                    val nb = nc and 0xFF
                    val diff = kotlin.math.abs(nr - cr) + kotlin.math.abs(ng - cg) + kotlin.math.abs(nb - cb)
                    if (diff <= colorSimilarityThreshold) {
                        sumR += nr * w
                        sumG += ng * w
                        sumB += nb * w
                        weight += w
                    }
                }

                accumulateNeighbor(prevRow + x, 2)
                accumulateNeighbor(nextRow + x, 2)
                accumulateNeighbor(idx - 1, 2)
                accumulateNeighbor(idx + 1, 2)
                accumulateNeighbor(prevRow + x - 1, 1)
                accumulateNeighbor(prevRow + x + 1, 1)
                accumulateNeighbor(nextRow + x - 1, 1)
                accumulateNeighbor(nextRow + x + 1, 1)

                if (weight > 4) {
                    val outR = (sumR + (weight shr 1)) / weight
                    val outG = (sumG + (weight shr 1)) / weight
                    val outB = (sumB + (weight shr 1)) / weight
                    dst[idx] = -0x1000000 or (outR shl 16) or (outG shl 8) or outB
                }
            }
        }
    }

    fun decodeRawFrames(bytes: ByteArray, maxFrames: Int = 60): List<RawGifFrame> {
        if (bytes.size < 14) return emptyList()
        // Verify "GIF87a" or "GIF89a"
        if (bytes[0] != 'G'.code.toByte() || bytes[1] != 'I'.code.toByte() || bytes[2] != 'F'.code.toByte()) {
            return emptyList()
        }

        val reader = ByteReader(bytes)
        reader.skip(6) // Header

        val width = reader.readU16Le()
        val height = reader.readU16Le()
        if (width <= 0 || height <= 0 || width > 2048 || height > 2048) return emptyList()

        val lsdPacked = reader.readU8()
        val hasGct = (lsdPacked and 0x80) != 0
        val gctSize = 1 shl ((lsdPacked and 0x07) + 1)
        reader.skip(2) // bgColorIndex + pixelAspect

        val gct: IntArray? = if (hasGct) reader.readColorTable(gctSize) else null

        val pixelCount = width * height
        val canvas = IntArray(pixelCount) { PURE_WHITE_ARGB }
        val prevCanvas = IntArray(pixelCount) { PURE_WHITE_ARGB }

        // Reusable LZW buffers
        val prefix = ShortArray(MAX_STACK_SIZE)
        val suffix = ByteArray(MAX_STACK_SIZE)
        val pixelStack = ByteArray(MAX_STACK_SIZE + 1)
        var indexBuffer = ByteArray(pixelCount)
        var blockStream = ByteArray(32 * 1024)

        var disposal = 0
        var hasTrans = false
        var transIndex = -1
        var delayMs = 80

        val results = ArrayList<RawGifFrame>(16)

        while (!reader.eof && results.size < maxFrames) {
            when (reader.readU8()) {
                0x21 -> {
                    // Extension block
                    when (reader.readU8()) {
                        0xF9 -> {
                            // Graphic Control Extension
                            val blockLen = reader.readU8()
                            if (blockLen >= 4) {
                                val gcePacked = reader.readU8()
                                disposal = (gcePacked ushr 2) and 0x07
                                hasTrans = (gcePacked and 0x01) != 0
                                val delayCs = reader.readU16Le()
                                delayMs = (if (delayCs <= 1) 8 else delayCs) * 10
                                transIndex = reader.readU8()
                                if (blockLen > 4) reader.skip(blockLen - 4)
                            } else if (blockLen > 0) {
                                reader.skip(blockLen)
                            }
                            reader.skipSubBlocks()
                        }
                        else -> reader.skipSubBlocks()
                    }
                }

                0x2C -> {
                    // Image Descriptor
                    val fx = reader.readU16Le()
                    val fy = reader.readU16Le()
                    val fw = reader.readU16Le()
                    val fh = reader.readU16Le()
                    val imgPacked = reader.readU8()
                    val hasLct = (imgPacked and 0x80) != 0
                    val interlaced = (imgPacked and 0x40) != 0
                    val lctSize = 1 shl ((imgPacked and 0x07) + 1)

                    val act = if (hasLct) reader.readColorTable(lctSize) else gct
                    val minCodeSize = reader.readU8()

                    // Gather LZW sub-blocks
                    var compressedLen = 0
                    while (!reader.eof) {
                        val subLen = reader.readU8()
                        if (subLen <= 0) break
                        if (compressedLen + subLen > blockStream.size) {
                            blockStream = blockStream.copyOf(maxOf(blockStream.size * 2, compressedLen + subLen))
                        }
                        val copied = reader.readBytesInto(blockStream, compressedLen, subLen)
                        compressedLen += copied
                        if (copied < subLen) break
                    }

                    val framePixelCount = fw * fh
                    if (act != null && fw > 0 && fh > 0 && minCodeSize in 2..11 && compressedLen > 0) {
                        if (indexBuffer.size < framePixelCount) {
                            indexBuffer = ByteArray(framePixelCount)
                        }
                        decodeLzw(
                            compressed = blockStream,
                            compressedLen = compressedLen,
                            minCodeSize = minCodeSize,
                            outIndices = indexBuffer,
                            expectedPixels = framePixelCount,
                            prefix = prefix,
                            suffix = suffix,
                            pixelStack = pixelStack
                        )

                        if (disposal == 3) {
                            System.arraycopy(canvas, 0, prevCanvas, 0, pixelCount)
                        }

                        compositeSubFrame(
                            canvas = canvas,
                            canvasW = width,
                            canvasH = height,
                            fx = fx,
                            fy = fy,
                            fw = fw,
                            fh = fh,
                            interlaced = interlaced,
                            indices = indexBuffer,
                            colorTable = act,
                            hasTrans = hasTrans,
                            transIndex = transIndex
                        )

                        // Snapshot full coalesced frame with pure-white studio backdrop normalization
                        val snapshot = IntArray(pixelCount)
                        for (p in 0 until pixelCount) {
                            val c = canvas[p]
                            val r = (c ushr 16) and 0xFF
                            val g = (c ushr 8) and 0xFF
                            val b = c and 0xFF
                            snapshot[p] = if (r >= 249 && g >= 249 && b >= 249) {
                                PURE_WHITE_ARGB
                            } else {
                                c or -0x1000000
                            }
                        }

                        results.add(
                            RawGifFrame(
                                pixels = snapshot,
                                delayMs = delayMs,
                                width = width,
                                height = height
                            )
                        )

                        // Post-frame disposal
                        when (disposal) {
                            2 -> {
                                val xEnd = (fx + fw).coerceAtMost(width)
                                val yEnd = (fy + fh).coerceAtMost(height)
                                for (row in fy.coerceAtLeast(0) until yEnd) {
                                    val rowOffset = row * width
                                    for (col in fx.coerceAtLeast(0) until xEnd) {
                                        canvas[rowOffset + col] = PURE_WHITE_ARGB
                                    }
                                }
                            }
                            3 -> System.arraycopy(prevCanvas, 0, canvas, 0, pixelCount)
                        }
                    }

                    // Reset GCE per GIF89a spec
                    disposal = 0
                    hasTrans = false
                    transIndex = -1
                    delayMs = 80
                }

                0x3B, -1 -> break // Trailer or EOF
                else -> {
                    // Ignore padding byte
                }
            }
        }

        return results
    }

    private fun compositeSubFrame(
        canvas: IntArray,
        canvasW: Int,
        canvasH: Int,
        fx: Int,
        fy: Int,
        fw: Int,
        fh: Int,
        interlaced: Boolean,
        indices: ByteArray,
        colorTable: IntArray,
        hasTrans: Boolean,
        transIndex: Int
    ) {
        var pass = 1
        var inc = 8
        var iline = 0

        for (i in 0 until fh) {
            var line = i
            if (interlaced) {
                if (iline >= fh) {
                    pass++
                    when (pass) {
                        2 -> iline = 4
                        3 -> {
                            iline = 2
                            inc = 4
                        }
                        4 -> {
                            iline = 1
                            inc = 2
                        }
                    }
                }
                line = iline
                iline += inc
            }

            val destY = line + fy
            if (destY in 0 until canvasH) {
                val destRowOffset = destY * canvasW
                val srcRowOffset = i * fw
                val maxCol = minOf(fw, canvasW - fx)
                val startCol = if (fx < 0) -fx else 0
                for (col in startCol until maxCol) {
                    val colorIdx = indices[srcRowOffset + col].toInt() and 0xFF
                    if (hasTrans && colorIdx == transIndex) continue
                    if (colorIdx < colorTable.size) {
                        canvas[destRowOffset + fx + col] = colorTable[colorIdx]
                    }
                }
            }
        }
    }

    private fun decodeLzw(
        compressed: ByteArray,
        compressedLen: Int,
        minCodeSize: Int,
        outIndices: ByteArray,
        expectedPixels: Int,
        prefix: ShortArray,
        suffix: ByteArray,
        pixelStack: ByteArray
    ) {
        val nullCode = -1
        val clear = 1 shl minCodeSize
        val endOfInformation = clear + 1
        var available = clear + 2
        var oldCode = nullCode
        var codeSize = minCodeSize + 1
        var codeMask = (1 shl codeSize) - 1

        for (code in 0 until clear) {
            prefix[code] = 0
            suffix[code] = code.toByte()
        }

        var datum = 0
        var bits = 0
        var first = 0
        var top = 0
        var pi = 0
        var bi = 0

        var i = 0
        while (i < expectedPixels) {
            if (top == 0) {
                if (bits < codeSize) {
                    if (bi >= compressedLen) break
                    datum += (compressed[bi].toInt() and 0xFF) shl bits
                    bits += 8
                    bi++
                    continue
                }
                var code = datum and codeMask
                datum = datum ushr codeSize
                bits -= codeSize

                if (code > available || code == endOfInformation) break
                if (code == clear) {
                    codeSize = minCodeSize + 1
                    codeMask = (1 shl codeSize) - 1
                    available = clear + 2
                    oldCode = nullCode
                    continue
                }
                if (oldCode == nullCode) {
                    pixelStack[top++] = suffix[code]
                    oldCode = code
                    first = code
                    continue
                }
                val inCode = code
                if (code == available) {
                    pixelStack[top++] = first.toByte()
                    code = oldCode
                }
                while (code > clear) {
                    if (top >= MAX_STACK_SIZE) break
                    pixelStack[top++] = suffix[code]
                    code = prefix[code].toInt() and 0xFFFF
                }
                first = suffix[code].toInt() and 0xFF
                if (top >= MAX_STACK_SIZE) break
                pixelStack[top++] = first.toByte()

                if (available < MAX_STACK_SIZE) {
                    prefix[available] = oldCode.toShort()
                    suffix[available] = first.toByte()
                    available++
                    if ((available and codeMask) == 0 && available < MAX_STACK_SIZE) {
                        codeSize++
                        codeMask += available
                    }
                }
                oldCode = inCode
            }

            top--
            outIndices[pi++] = pixelStack[top]
            i++
        }

        while (pi < expectedPixels) {
            outIndices[pi++] = 0
        }
    }

    private class ByteReader(private val data: ByteArray) {
        var pos: Int = 0
        val eof: Boolean get() = pos >= data.size

        fun readU8(): Int = if (pos < data.size) data[pos++].toInt() and 0xFF else -1

        fun readU16Le(): Int {
            val lo = readU8()
            val hi = readU8()
            if (lo < 0 || hi < 0) return 0
            return lo or (hi shl 8)
        }

        fun skip(count: Int) {
            pos = (pos + count).coerceIn(0, data.size)
        }

        fun skipSubBlocks() {
            while (!eof) {
                val len = readU8()
                if (len <= 0) break
                skip(len)
            }
        }

        fun readBytesInto(dest: ByteArray, destOffset: Int, length: Int): Int {
            val available = (data.size - pos).coerceAtLeast(0)
            val toCopy = minOf(length, available)
            if (toCopy > 0) {
                System.arraycopy(data, pos, dest, destOffset, toCopy)
                pos += toCopy
            }
            return toCopy
        }

        fun readColorTable(numColors: Int): IntArray {
            val table = IntArray(numColors)
            for (i in 0 until numColors) {
                val r = readU8().coerceAtLeast(0)
                val g = readU8().coerceAtLeast(0)
                val b = readU8().coerceAtLeast(0)
                table[i] = (-0x1000000) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)
            }
            return table
        }
    }
}
