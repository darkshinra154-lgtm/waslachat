package com.example.core

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

data class ApkSignatureInfo(
    val packageName: String,
    val sha1: String,
    val sha256: String,
    val sha1Compact: String
)

object SignatureDiagnostics {
    @Suppress("DEPRECATION")
    fun readCurrentApkSignature(context: Context): ApkSignatureInfo {
        val pkgName = context.packageName
        return runCatching {
            val pm = context.packageManager
            val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo
                if (signingInfo != null) {
                    val sigs = if (signingInfo.hasMultipleSigners()) {
                        signingInfo.apkContentsSigners
                    } else {
                        signingInfo.signingCertificateHistory
                    }
                    sigs?.firstOrNull()?.toByteArray()
                } else {
                    null
                }
            } else {
                val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNATURES)
                info.signatures?.firstOrNull()?.toByteArray()
            }

            if (certBytes == null) {
                ApkSignatureInfo(pkgName, "غير متاح", "غير متاح", "")
            } else {
                val sha1 = digestHex(certBytes, "SHA-1")
                val sha256 = digestHex(certBytes, "SHA-256")
                ApkSignatureInfo(
                    packageName = pkgName,
                    sha1 = sha1,
                    sha256 = sha256,
                    sha1Compact = sha1.replace(":", "").lowercase()
                )
            }
        }.getOrElse {
            ApkSignatureInfo(pkgName, "تعذرت القراءة", "تعذرت القراءة", "")
        }
    }

    private fun digestHex(bytes: ByteArray, algorithm: String): String {
        val md = MessageDigest.getInstance(algorithm)
        val digest = md.digest(bytes)
        return digest.joinToString(":") { b -> "%02X".format(b) }
    }
}
