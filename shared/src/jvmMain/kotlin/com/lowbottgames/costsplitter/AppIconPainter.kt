package com.lowbottgames.costsplitter

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import costsplitter.shared.generated.resources.Res
import costsplitter.shared.generated.resources.ic_logo
import org.jetbrains.compose.resources.painterResource

@Composable
fun appIconPainter(): Painter = painterResource(Res.drawable.ic_logo)
