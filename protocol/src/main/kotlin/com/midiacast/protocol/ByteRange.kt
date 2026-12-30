package com.midiacast.protocol

data class ByteRange(val start: Long, val endInclusive: Long) {
    val length: Long get() = endInclusive - start + 1

    companion object {
        fun parse(header: String, size: Long): ByteRange? {
            val spec = header.trim().removePrefix("bytes=")
            if (spec == header.trim() || ',' in spec || '-' !in spec) return null
            val first = spec.substringBefore('-')
            val last = spec.substringAfter('-')
            if (first.isEmpty()) {
                val suffix = last.toLongOrNull() ?: return null
                if (suffix <= 0 || size <= 0) return null
                return ByteRange((size - suffix).coerceAtLeast(0), size - 1)
            }
            val start = first.toLongOrNull() ?: return null
            val end = if (last.isEmpty()) size - 1 else last.toLongOrNull() ?: return null
            if (start < 0 || start >= size || end < start) return null
            return ByteRange(start, end.coerceAtMost(size - 1))
        }
    }
}
