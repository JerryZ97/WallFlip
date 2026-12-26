// Compatibility shim for MIUIX v0.9.3 composite build.
// WallFlip targets MIUIX 1.0.0-alpha01, where LocalSmoothRounding lives in the shapes package.
package top.yukonga.miuix.kmp.shapes

import androidx.compose.runtime.staticCompositionLocalOf

/** Whether Miuix components use G2-continuity smooth rounded corners. Defaults to true. */
val LocalSmoothRounding = staticCompositionLocalOf { true }
