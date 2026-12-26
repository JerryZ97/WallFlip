// Compatibility shim for MIUIX v0.9.3 composite build.
// WallFlip targets MIUIX 1.0.0-alpha01, where extended icons are top-level values
// in top.yukonga.miuix.kmp.icon.extended. In v0.9.3 they are extension properties on MiuixIcons.
package top.yukonga.miuix.kmp.icon.extended

import androidx.compose.ui.graphics.vector.ImageVector
import top.yukonga.miuix.kmp.icon.MiuixIcons

val Add: ImageVector get() = MiuixIcons.Add
val Album: ImageVector get() = MiuixIcons.Album
val Back: ImageVector get() = MiuixIcons.Back
val ChevronForward: ImageVector get() = MiuixIcons.ChevronForward
val Close: ImageVector get() = MiuixIcons.Close
val Delete: ImageVector get() = MiuixIcons.Delete
val Edit: ImageVector get() = MiuixIcons.Edit
val More: ImageVector get() = MiuixIcons.More
val Ok: ImageVector get() = MiuixIcons.Ok
val Photos: ImageVector get() = MiuixIcons.Photos
val Reset: ImageVector get() = MiuixIcons.Reset
val SelectAll: ImageVector get() = MiuixIcons.SelectAll
val Settings: ImageVector get() = MiuixIcons.Settings
