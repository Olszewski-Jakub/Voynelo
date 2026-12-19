package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

/** Minimal RFC4180-ish CSV reader for GTFS text tables. */
object GtfsCsv {
    fun readRows(input: InputStream): List<Map<String, String>> {
        val rows = mutableListOf<Map<String, String>>()
        forEachRow(input) { rows += it }
        return rows
    }

    fun forEachRow(
        input: InputStream,
        consumer: (Map<String, String>) -> Unit,
    ): Int {
        BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8)).use { reader ->
            val headerLine = reader.readLine() ?: return 0
            val headers = parseLine(headerLine).map { it.trim() }
            require(headers.isNotEmpty()) { "CSV header is empty" }
            require(headers.all { it.isNotBlank() }) { "CSV header contains blank column names" }
            var count = 0
            var line = reader.readLine()
            while (line != null) {
                if (line.isNotBlank()) {
                    val values = parseLine(line)
                    val row = linkedMapOf<String, String>()
                    headers.forEachIndexed { index, name ->
                        row[name] = values.getOrElse(index) { "" }.trim()
                    }
                    consumer(row)
                    count++
                }
                line = reader.readLine()
            }
            return count
        }
    }

    fun parseLine(line: String): List<String> {
        val values = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false // pragma: allowlist secret
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    values += current.toString()
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        values += current.toString()
        return values
    }
}
