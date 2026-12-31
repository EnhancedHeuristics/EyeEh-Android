package ca.eyeeh.app.probe

import ca.eyeeh.app.data.model.DnssecPosture
import ca.eyeeh.app.data.model.LocalProbeResult
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object ProbeReportFormatter {
    fun formatTextReport(results: List<LocalProbeResult>, isFrench: Boolean): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val header = if (isFrench) {
            "Rapport de sondes locales EyeEh (${results.size} vérifications)\nGénéré : ${fmt.format(Date())}\n"
        } else {
            "EyeEh Local Probe Diagnostic Report (${results.size} checks)\nGenerated: ${fmt.format(Date())}\n"
        }
        val body = results.joinToString("\n---\n") { r ->
            buildString {
                appendLine("${r.serviceName} (${r.targetHost}:${r.port}) [${r.probeType.code}]")
                appendLine("Time: ${fmt.format(Date(r.timestampMs))} | Transport: ${r.transportType}")
                appendLine("Local: ${r.localStatus.name} | Backend: ${r.backendStatus?.name ?: "N/A"} | Verdict: ${r.comparisonVerdict.code}")
                val timings = listOfNotNull(
                    r.dnsMs?.let { "DNS=${it}ms" },
                    r.tcpMs?.let { "TCP=${it}ms" },
                    r.tlsMs?.let { "TLS=${it}ms" },
                    r.ttfbMs?.let { "TTFB=${it}ms" },
                    r.totalMs?.let { "Total=${it}ms" }
                ).joinToString(", ")
                if (timings.isNotBlank()) appendLine("Timings: $timings")
                r.httpStatusCode?.let { appendLine("HTTP: $it ${r.tlsVersion ?: ""}".trim()) }
                r.dohDnssecAd?.let { appendLine("DNSSEC AD: $it (${r.dohAnswerSummary ?: ""})") }
                val postureAlgs = r.dnssecAlgorithms?.takeIf { it.isNotEmpty() }
                if (postureAlgs != null) {
                    appendLine(
                        "DNSSEC Algorithms: " + postureAlgs.joinToString(", ") {
                            DnssecPosture.formatAlgorithmSummary(it, isFrench)
                        }
                    )
                } else {
                    r.dnssecPosture?.let {
                        appendLine("DNSSEC Posture: ${DnssecPosture.humanPostureLabel(it, isFrench)}")
                    }
                }
                r.oidcValid?.let { appendLine("OIDC Valid: $it (${r.oidcIssuer ?: "unknown"})") }
                if (r.resolvedIps.isNotEmpty()) appendLine("IPs: ${r.resolvedIps.joinToString(", ")}")
                r.errorMessage?.let { appendLine("Error: $it") }
            }.trimEnd()
        }
        return "$header\n$body"
    }
}
