package com.example.ui

import android.graphics.BlurMaskFilter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ActionButtonRole
import com.example.ui.theme.BadgeColCyan
import com.example.ui.theme.BadgeOnDutyBlue
import com.example.ui.theme.BadgePlGold
import com.example.ui.theme.EmeraldOptimal
import com.example.ui.theme.IosSharpBadgeShape
import com.example.ui.theme.IosSharpButtonShape
import com.example.ui.theme.IosSharpCardShape
import com.example.ui.theme.IosSharpMicroShape
import com.example.ui.theme.IosSharpSquircleShape
import com.example.ui.theme.IosSharpWellShape
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFunctionalActionColors
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.NeumorphicColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.min

private fun outlineToComposePath(outline: Outline): Path = when (outline) {
  is Outline.Generic -> outline.path
  is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
  is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
}

private fun makeBlurPaint(color: Color, blurPx: Float): android.graphics.Paint {
  return android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
    this.color = color.toArgb()
    style = android.graphics.Paint.Style.FILL
    if (blurPx > 0.5f) {
      runCatching {
        maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
      }
    }
  }
}

/**
 * Machined keycap press-depression micro-scale modifier.
 * Smoothly depresses any interactive surface while held and springs back cleanly on release.
 */
@Composable
fun Modifier.neumorphicPressScale(
  interactionSource: MutableInteractionSource,
  pressedScale: Float = 0.974f
): Modifier {
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) pressedScale else 1f,
    animationSpec = spring(
      dampingRatio = 0.68f,
      stiffness = Spring.StiffnessMediumLow
    ),
    label = "neu_press_scale"
  )
  return this.graphicsLayer {
    scaleX = scale
    scaleY = scale
  }
}

/**
 * Calm, Swiss-instrument ambient breathing telemetry dot (2.8s soft outer halo + crisp core dot).
 */
@Composable
fun BreathingTelemetryDot(
  color: Color,
  modifier: Modifier = Modifier,
  dotSize: Dp = 6.dp,
  haloScaleMax: Float = 2.05f,
  borderColor: Color? = null
) {
  val transition = rememberInfiniteTransition(label = "telemetry_breathe")
  val pulse by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "telemetry_pulse_fraction"
  )
  val haloScale = 1f + ((haloScaleMax - 1f) * pulse)
  val haloAlpha = (1f - pulse) * 0.42f

  Box(
    modifier = modifier.size(dotSize * 1.9f),
    contentAlignment = Alignment.Center
  ) {
    Box(
      modifier = Modifier
        .size(dotSize)
        .graphicsLayer {
          scaleX = haloScale
          scaleY = haloScale
          alpha = haloAlpha
        }
        .clip(CircleShape)
        .background(color)
    )
    Box(
      modifier = Modifier
        .size(dotSize)
        .clip(CircleShape)
        .background(color)
        .then(
          if (borderColor != null) Modifier.border(1.dp, borderColor, CircleShape) else Modifier
        )
    )
  }
}

/**
 * Core ui-neumorphism 3D Extruded / Raised Soft-UI Modifier with Dual-Layer Optical Studio Shadows
 * (tight grounding contact shadow + soft diffused ambient penumbra) and accent-refracted 45-degree specular bevel rim.
 */
@Composable
fun Modifier.neumorphicExtruded(
  shape: Shape = IosSharpCardShape,
  elevation: Dp = 6.dp,
  blurRadius: Dp = 12.dp,
  accentTint: Color? = null,
  accentTintAlpha: Float = 0.045f,
  surfaceColor: Color? = null,
  showBorder: Boolean = true,
  borderAlpha: Float = 0.48f,
  neu: NeumorphicColors = LocalNeumorphicColors.current
): Modifier {
  val isVividFill = surfaceColor != null &&
    surfaceColor != neu.surfaceRaised &&
    surfaceColor != neu.baseBg &&
    surfaceColor != neu.surfaceInset
  val baseFill = if (isVividFill) {
    surfaceColor!!
  } else if (accentTint != null && accentTintAlpha > 0.10f) {
    lerp(neu.surfaceRaised, accentTint, (accentTintAlpha * 0.35f).coerceIn(0f, 0.08f))
  } else {
    surfaceColor ?: neu.surfaceRaised
  }
  val topLeftConvex = if (isVividFill) {
    lerp(baseFill, Color.White, 0.25f)
  } else {
    lerp(baseFill, neu.bevelHighlight, if (neu.isDark) 0.27f else 0.58f)
  }
  val bottomRightConvex = if (isVividFill) {
    lerp(baseFill, Color.Black, 0.20f)
  } else {
    lerp(baseFill, neu.darkShadow, if (neu.isDark) 0.22f else 0.15f)
  }

  // Honor borderAlpha & refract a subtle whisper of accentTint along the 45° bevel rim
  val rimStrength = (borderAlpha / 0.48f).coerceIn(0.45f, 1.35f)
  val rimStartBase = if (isVividFill) {
    Color.White.copy(alpha = (0.76f * rimStrength).coerceIn(0.35f, 0.92f))
  } else {
    neu.lightShadow.copy(alpha = ((if (neu.isDark) 0.68f else 0.94f) * rimStrength).coerceIn(0.28f, 0.98f))
  }
  val rimMidBase = if (isVividFill) {
    baseFill.copy(alpha = 0.35f)
  } else if (accentTint != null && accentTintAlpha > 0.02f) {
    lerp(neu.lightShadow, accentTint, 0.38f).copy(
      alpha = ((if (neu.isDark) 0.26f else 0.34f) * rimStrength).coerceIn(0.12f, 0.55f)
    )
  } else {
    neu.lightShadow.copy(alpha = ((if (neu.isDark) 0.18f else 0.36f) * rimStrength).coerceIn(0.10f, 0.52f))
  }
  val rimEndBase = if (isVividFill) {
    Color.Black.copy(alpha = (0.30f * rimStrength).coerceIn(0.16f, 0.48f))
  } else if (accentTint != null && accentTintAlpha > 0.06f) {
    lerp(neu.darkShadow, accentTint, 0.24f).copy(
      alpha = ((if (neu.isDark) 0.46f else 0.28f) * rimStrength).coerceIn(0.14f, 0.58f)
    )
  } else {
    neu.darkShadow.copy(alpha = ((if (neu.isDark) 0.48f else 0.26f) * rimStrength).coerceIn(0.14f, 0.56f))
  }

  val penumbraDark = if (isVividFill) {
    lerp(neu.darkShadow, baseFill, 0.30f).copy(alpha = if (neu.isDark) 0.72f else 0.62f)
  } else {
    neu.darkShadow.copy(alpha = if (neu.isDark) 0.78f else 0.68f)
  }
  val contactDark = if (isVividFill) {
    lerp(neu.darkShadow, baseFill, 0.36f).copy(alpha = if (neu.isDark) 0.68f else 0.54f)
  } else {
    neu.darkShadow.copy(alpha = if (neu.isDark) 0.64f else 0.48f)
  }
  val penumbraLight = neu.lightShadow.copy(alpha = if (neu.isDark) 0.64f else 0.88f)
  val contactLight = neu.lightShadow.copy(alpha = if (neu.isDark) 0.52f else 0.76f)

  return this
    .drawWithCache {
      val offsetPx = (elevation.toPx() * 1.04f)
      val blurPx = (blurRadius.toPx() * 1.18f)
      val contactOffsetPx = offsetPx * 0.42f
      val contactBlurPx = (blurPx * 0.40f).coerceAtLeast(1.2f)
      val penumbraOffsetPx = offsetPx * 1.12f
      val penumbraBlurPx = (blurPx * 1.12f).coerceAtLeast(2f)

      val outline = shape.createOutline(size, layoutDirection, this)
      val composePath = outlineToComposePath(outline)
      val androidPath = composePath.asAndroidPath()

      val penumbraLightPaint = makeBlurPaint(penumbraLight, penumbraBlurPx * 0.94f)
      val contactLightPaint = makeBlurPaint(contactLight, contactBlurPx)
      val penumbraDarkPaint = makeBlurPaint(penumbraDark, penumbraBlurPx)
      val contactDarkPaint = makeBlurPaint(contactDark, contactBlurPx)

      val endOffset = Offset(
        x = size.width.coerceAtLeast(64f),
        y = size.height.coerceAtLeast(64f)
      )
      val convexSurfaceBrush = Brush.linearGradient(
        colors = listOf(topLeftConvex, baseFill, bottomRightConvex),
        start = Offset.Zero,
        end = endOffset
      )
      val bevelRimBrush = Brush.linearGradient(
        colors = listOf(rimStartBase, rimMidBase, rimEndBase),
        start = Offset.Zero,
        end = endOffset
      )
      val rimStrokeWidth = (if (isVividFill) 1.2.dp else 1.15.dp).toPx()

      onDrawBehind {
        // 1. Dual-Layer Optical Studio Cast Shadows:
        //    Wide Ambient Penumbra + Tight Grounding Contact Shadow
        drawIntoCanvas { canvas ->
          val nc = canvas.nativeCanvas
          if (offsetPx > 0.35f) {
            // Soft outer specular penumbra
            nc.save()
            nc.translate(-penumbraOffsetPx, -penumbraOffsetPx)
            nc.drawPath(androidPath, penumbraLightPaint)
            nc.restore()

            // Crisp contact highlight edge
            nc.save()
            nc.translate(-contactOffsetPx, -contactOffsetPx)
            nc.drawPath(androidPath, contactLightPaint)
            nc.restore()

            // Wide soft ambient drop shadow
            nc.save()
            nc.translate(penumbraOffsetPx, penumbraOffsetPx)
            nc.drawPath(androidPath, penumbraDarkPaint)
            nc.restore()

            // Crisp grounding contact shadow
            nc.save()
            nc.translate(contactOffsetPx, contactOffsetPx)
            nc.drawPath(androidPath, contactDarkPaint)
            nc.restore()
          }
        }

        // 2. 135-Degree 3D Convex Dome Surface Fill
        drawPath(
          path = composePath,
          brush = convexSurfaceBrush
        )

        // 3. Sculpted 3D Bevel Rim with subtle accent edge refraction
        if (showBorder) {
          drawPath(
            path = composePath,
            brush = bevelRimBrush,
            style = Stroke(width = rimStrokeWidth)
          )
        }
      }
    }
    .clip(shape)
}

/**
 * Core ui-neumorphism 3D Inset / Carved Soft-UI Modifier.
 * Renders a physically pressed concave cushion well with dual-layer inner shadows
 * (ambient pocket shadow + crisp machined inner lip crease) and optional accent-tinted inner catch-light.
 */
@Composable
fun Modifier.neumorphicInset(
  shape: Shape = IosSharpWellShape,
  depth: Dp = 4.dp,
  blurRadius: Dp = 8.dp,
  accentTint: Color? = null,
  accentTintAlpha: Float = 0.06f,
  surfaceColor: Color? = null,
  borderColor: Color? = null,
  neu: NeumorphicColors = LocalNeumorphicColors.current
): Modifier {
  val baseFill = surfaceColor ?: if (accentTint != null && accentTintAlpha > 0.10f) {
    lerp(neu.surfaceInset, accentTint, (accentTintAlpha * 0.45f).coerceIn(0f, 0.12f))
  } else {
    neu.surfaceInset
  }
  val concaveTopLeft = lerp(baseFill, neu.darkShadow, if (neu.isDark) 0.28f else 0.18f)
  val concaveBottomRight = lerp(baseFill, neu.lightShadow, if (neu.isDark) 0.22f else 0.72f)
  val innerRimTopLeft = if (borderColor != null) {
    lerp(neu.darkShadow, borderColor, 0.42f).copy(alpha = if (neu.isDark) 0.76f else 0.58f)
  } else {
    neu.darkShadow.copy(alpha = if (neu.isDark) 0.72f else 0.52f)
  }
  val innerRimMid = borderColor?.copy(alpha = 0.34f) ?: Color.Transparent
  val innerRimBottomRight = if (borderColor != null) {
    lerp(neu.lightShadow, borderColor, 0.26f).copy(alpha = if (neu.isDark) 0.72f else 0.96f)
  } else {
    neu.lightShadow.copy(alpha = if (neu.isDark) 0.68f else 0.98f)
  }

  return this
    .clip(shape)
    .drawWithCache {
      val isMicroWell = size.minDimension <= 36.dp.toPx()
      val offsetPx = (depth.toPx() * if (isMicroWell) 0.85f else 1.06f)
      val blurPx = (blurRadius.toPx() * if (isMicroWell) 0.92f else 1.16f)
      val creaseOffsetPx = offsetPx * 0.44f
      val creaseBlurPx = (blurPx * 0.40f).coerceAtLeast(1.2f)

      val outline = shape.createOutline(size, layoutDirection, this)
      val holePath = outlineToComposePath(outline)
      val pad = (blurPx * 2f) + offsetPx + 24f
      val outerRect = Path().apply {
        addRect(Rect(-pad, -pad, size.width + pad, size.height + pad))
      }
      val ringPath = Path.combine(PathOperation.Difference, outerRect, holePath)
      val androidRing = ringPath.asAndroidPath()
      val darkAlpha = if (isMicroWell) {
        if (neu.isDark) 0.74f else 0.62f
      } else {
        if (neu.isDark) 0.78f else 0.72f
      }
      val creaseDarkAlpha = if (neu.isDark) 0.56f else 0.42f
      val lightAlpha = if (isMicroWell) {
        if (neu.isDark) 0.68f else 0.94f
      } else {
        if (neu.isDark) 0.82f else 0.96f
      }
      val darkPaint = makeBlurPaint(neu.darkShadow.copy(alpha = darkAlpha), blurPx)
      val creaseDarkPaint = makeBlurPaint(neu.darkShadow.copy(alpha = creaseDarkAlpha), creaseBlurPx)
      val lightPaint = makeBlurPaint(neu.lightShadow.copy(alpha = lightAlpha), blurPx)
      val endOffset = Offset(
        x = size.width.coerceAtLeast(48f),
        y = size.height.coerceAtLeast(48f)
      )
      val concaveSurfaceBrush = Brush.linearGradient(
        colors = listOf(concaveTopLeft, baseFill, concaveBottomRight),
        start = Offset.Zero,
        end = endOffset
      )
      val innerEtchRimBrush = Brush.linearGradient(
        colors = listOf(innerRimTopLeft, innerRimMid, innerRimBottomRight),
        start = Offset.Zero,
        end = endOffset
      )

      onDrawBehind {
        // 1. Concave 135-Degree Recessed Cushion Fill
        drawPath(
          path = holePath,
          brush = concaveSurfaceBrush
        )

        // 2. Dual-Layer Inner Cast Shadows (Deep Ambient Wall + Tight Machined Lip Crease + Specular Catch-Light)
        drawIntoCanvas { canvas ->
          canvas.save()
          canvas.clipPath(holePath)
          val nc = canvas.nativeCanvas
          nc.save()
          nc.translate(offsetPx, offsetPx)
          nc.drawPath(androidRing, darkPaint)
          nc.restore()

          if (!isMicroWell) {
            nc.save()
            nc.translate(creaseOffsetPx, creaseOffsetPx)
            nc.drawPath(androidRing, creaseDarkPaint)
            nc.restore()
          }

          nc.save()
          nc.translate(-offsetPx, -offsetPx)
          nc.drawPath(androidRing, lightPaint)
          nc.restore()
          canvas.restore()
        }

        // 3. Carved Inner Lip Rim (Directional Etched Groove with optional accent catch-light)
        drawPath(
          path = holePath,
          brush = innerEtchRimBrush,
          style = Stroke(width = 1.15.dp.toPx())
        )
      }
    }
}

/**
 * Authentic ui-neumorphism 3D Carved Horizontal Grooved Divider.
 * Replaces flat 1-line dividers with a 2-layer etched groove (top 1.25.dp dark shadow + bottom 1.25.dp specular highlight).
 */
@Composable
fun NeumorphicGroovedDivider(
  modifier: Modifier = Modifier,
  accentTint: Color? = null
) {
  val neu = LocalNeumorphicColors.current
  val topGroove = if (accentTint != null) {
    lerp(neu.darkShadow, accentTint, 0.25f).copy(alpha = if (neu.isDark) 0.85f else 0.72f)
  } else {
    neu.darkShadow.copy(alpha = if (neu.isDark) 0.85f else 0.72f)
  }
  val bottomHighlight = neu.lightShadow.copy(alpha = if (neu.isDark) 0.58f else 0.96f)

  Column(modifier = modifier.fillMaxWidth()) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(1.25.dp)
        .background(topGroove)
    )
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(1.25.dp)
        .background(bottomHighlight)
    )
  }
}

/**
 * Tactile 3D Neumorphic Checkbox (Carved Inset Square Well when unchecked -> Extruded 3D Jewel Keycap with spring reveal when checked).
 */
@Composable
fun NeumorphicCheckbox(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  accentColor: Color = LocalNeumorphicColors.current.primaryAccent
) {
  val neu = LocalNeumorphicColors.current
  val haptics = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val checkScale by animateFloatAsState(
    targetValue = if (checked) 1f else 0.35f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium
    ),
    label = "neu_checkbox_scale"
  )
  val checkAlpha by animateFloatAsState(
    targetValue = if (checked) 1f else 0f,
    animationSpec = tween(durationMillis = 160),
    label = "neu_checkbox_alpha"
  )
  Box(
    modifier = modifier
      .size(26.dp)
      .neumorphicPressScale(interactionSource, pressedScale = 0.90f)
      .then(
        if (checked) {
          Modifier.neumorphicExtruded(
            shape = IosSharpMicroShape,
            elevation = 3.dp,
            blurRadius = 6.dp,
            surfaceColor = accentColor,
            showBorder = true,
            borderAlpha = 0.55f,
            neu = neu
          )
        } else {
          Modifier.neumorphicInset(
            shape = IosSharpMicroShape,
            depth = 3.dp,
            blurRadius = 6.dp,
            neu = neu
          )
        }
      )
      .clickable(
        interactionSource = interactionSource,
        indication = null
      ) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onCheckedChange(!checked)
      },
    contentAlignment = Alignment.Center
  ) {
    if (checkAlpha > 0.02f) {
      Icon(
        imageVector = Icons.Default.CheckCircle,
        contentDescription = "Checked",
        tint = Color.White,
        modifier = Modifier
          .size(16.dp)
          .graphicsLayer {
            scaleX = checkScale
            scaleY = checkScale
            alpha = checkAlpha
          }
      )
    }
    if (!checked) {
      Box(
        modifier = Modifier
          .size(8.dp)
          .clip(IosSharpMicroShape)
          .background(neu.darkShadow.copy(alpha = 0.35f))
      )
    }
  }
}

/**
 * 3D Carved Inset Well Modifier for OutlinedTextField / Input Containers.
 */
@Composable
fun Modifier.neumorphicTextFieldWell(
  shape: Shape = IosSharpWellShape,
  accentTint: Color? = null
): Modifier {
  return this.neumorphicInset(
    shape = shape,
    depth = 3.5.dp,
    blurRadius = 7.dp,
    accentTint = accentTint,
    accentTintAlpha = 0.05f
  )
}

/**
 * Reusable Neumorphic Soft-UI 3D Pill/Track Linear Progress Bar (Carved 3D Inset trough + Spring-Animated Convex 3D Glowing Fill + Specular Top Sheen).
 */
@Composable
fun NeumorphicLinearProgress(
  progress: Float,
  accentColor: Color,
  modifier: Modifier = Modifier,
  height: Dp = 10.dp
) {
  val clampedTarget = progress.coerceIn(0f, 1f)
  val animatedProgress by animateFloatAsState(
    targetValue = clampedTarget,
    animationSpec = spring(
      dampingRatio = 0.82f,
      stiffness = 260f
    ),
    label = "neu_linear_progress"
  )
  val topGloss = lerp(accentColor, Color.White, 0.38f)
  val bottomDepth = lerp(accentColor, Color.Black, 0.16f)
  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(height)
      .neumorphicInset(
        shape = IosSharpMicroShape,
        depth = 2.5.dp,
        blurRadius = 5.dp
      )
      .padding(1.75.dp)
  ) {
    if (animatedProgress > 0.01f) {
      Box(
        modifier = Modifier
          .fillMaxWidth(animatedProgress.coerceIn(0.05f, 1f))
          .fillMaxHeight()
          .clip(IosSharpMicroShape)
          .background(
            Brush.verticalGradient(
              colors = listOf(
                topGloss,
                accentColor,
                bottomDepth
              )
            )
          )
          .border(
            width = 0.6.dp,
            color = Color.White.copy(alpha = 0.48f),
            shape = IosSharpMicroShape
          )
      ) {
        // Whisper-thin upper specular glint line along the filled capsule
        Box(
          modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .padding(horizontal = 3.dp, vertical = 1.dp)
            .height(1.2.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.42f))
        )
      }
    }
  }
}

/**
 * Standardized Tactile 3D Neumorphic Functional Action Keycap Button with physical press-depression physics.
 * Physically depresses into the clay when pressed (scale 0.974x + elevation/shadow collapse) and springs back cleanly.
 */
@Composable
fun NeumorphicFunctionalButton(
  text: String,
  role: ActionButtonRole,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  enabled: Boolean = true,
  compact: Boolean = false
) {
  val neu = LocalNeumorphicColors.current
  val actions = LocalFunctionalActionColors.current
  val haptics = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val roleColor = actions.colorFor(role)
  val fillColor = if (enabled) roleColor else neu.surfaceInset
  val contentColor = if (enabled) Color.White else neu.textSecondary.copy(alpha = 0.65f)

  val restingElevation = if (compact) 4.dp else 5.5.dp
  val restingBlur = if (compact) 8.dp else 11.dp
  val dynamicElevation by animateDpAsState(
    targetValue = if (isPressed) restingElevation * 0.28f else restingElevation,
    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
    label = "neu_btn_elevation"
  )
  val dynamicBlur by animateDpAsState(
    targetValue = if (isPressed) restingBlur * 0.35f else restingBlur,
    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
    label = "neu_btn_blur"
  )

  Box(
    modifier = modifier
      .height(if (compact) 38.dp else 48.dp)
      .then(
        if (enabled) {
          Modifier
            .neumorphicPressScale(interactionSource, pressedScale = 0.974f)
            .neumorphicExtruded(
              shape = IosSharpButtonShape,
              elevation = dynamicElevation,
              blurRadius = dynamicBlur,
              surfaceColor = fillColor,
              showBorder = true,
              borderAlpha = if (isPressed) 0.32f else 0.56f,
              neu = neu
            )
            .clickable(
              interactionSource = interactionSource,
              indication = null,
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
              }
            )
        } else {
          Modifier.neumorphicInset(
            shape = IosSharpButtonShape,
            depth = 2.5.dp,
            blurRadius = 5.dp,
            surfaceColor = fillColor,
            neu = neu
          )
        }
      ),
    contentAlignment = Alignment.Center
  ) {
    Row(
      modifier = Modifier.padding(horizontal = if (compact) 12.dp else 16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = text,
          tint = contentColor,
          modifier = Modifier.size(if (compact) 15.dp else 17.dp)
        )
      }
      Text(
        text = text,
        color = contentColor,
        fontWeight = FontWeight.ExtraBold,
        fontSize = if (compact) 11.5.sp else 13.sp,
        lineHeight = if (compact) 14.sp else 16.sp,
        letterSpacing = (-0.15).sp,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

/**
 * Reusable ui-neumorphism Tactile 3D Soft-UI Switch
 * (Carved Inset Track + 3D Extruded Dome Thumb with press squish & glowing LED halo).
 */
@Composable
fun NeumorphicSwitch(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  accentColor: Color = LocalNeumorphicColors.current.primaryAccent
) {
  val neu = LocalNeumorphicColors.current
  val haptics = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val thumbWidth by animateDpAsState(
    targetValue = if (isPressed) 27.dp else 24.dp,
    animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
    label = "neu_switch_thumb_w"
  )
  val thumbOffset by animateDpAsState(
    targetValue = if (checked) (if (isPressed) 20.dp else 23.dp) else 3.dp,
    animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
    label = "neu_switch_offset"
  )
  val trackBg by animateColorAsState(
    targetValue = if (checked) lerp(neu.surfaceInset, accentColor, 0.28f) else neu.surfaceInset,
    animationSpec = spring(),
    label = "neu_switch_bg"
  )
  val thumbBg by animateColorAsState(
    targetValue = if (checked) accentColor else neu.surfaceRaised,
    animationSpec = spring(),
    label = "neu_switch_thumb_bg"
  )

  Box(
    modifier = modifier
      .width(52.dp)
      .height(30.dp)
      .neumorphicInset(
        shape = IosSharpButtonShape,
        depth = 3.dp,
        blurRadius = 6.dp,
        surfaceColor = trackBg,
        borderColor = if (checked) accentColor.copy(alpha = 0.55f) else null
      )
      .clickable(
        interactionSource = interactionSource,
        indication = null
      ) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onCheckedChange(!checked)
      },
    contentAlignment = Alignment.CenterStart
  ) {
    Box(
      modifier = Modifier
        .offset(x = thumbOffset)
        .width(thumbWidth)
        .height(24.dp)
        .neumorphicExtruded(
          shape = CircleShape,
          elevation = if (isPressed) 1.5.dp else 2.6.dp,
          blurRadius = if (isPressed) 3.dp else 5.dp,
          surfaceColor = thumbBg,
          showBorder = true,
          borderAlpha = 0.58f
        ),
      contentAlignment = Alignment.Center
    ) {
      if (checked) {
        Box(
          modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.28f))
        )
      }
      Box(
        modifier = Modifier
          .size(6.dp)
          .clip(CircleShape)
          .background(if (checked) Color.White else neu.darkShadow.copy(alpha = 0.65f))
      )
    }
  }
}

/**
 * Full-bleed Sculpted 3D Neumorphic Soft-UI Backdrop with dual top radial ambient light blooms.
 * Uses a cohesive matte surface tone with subtle architectural light diffusion so both
 * #FFFFFF top-left specular highlights and cool bottom-right shadows pop with true 3D physical extrusion.
 */
@Composable
fun IosAmbientGlassBackdrop(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit
) {
  val neu = LocalNeumorphicColors.current
  val topVertical = lerp(neu.baseBg, neu.bevelHighlight, if (neu.isDark) 0.08f else 0.18f)
  val midVertical = neu.baseBg
  val bottomVertical = lerp(neu.baseBg, neu.darkShadow, if (neu.isDark) 0.12f else 0.06f)
  val topLeftBloom = neu.primaryAccent.copy(alpha = if (neu.isDark) 0.11f else 0.055f)
  val topRightBloom = neu.secondaryAccent.copy(alpha = if (neu.isDark) 0.09f else 0.045f)

  Box(
    modifier = modifier
      .fillMaxSize()
      .drawWithCache {
        val vBrush = Brush.verticalGradient(
          colors = listOf(topVertical, midVertical, bottomVertical)
        )
        val leftRadial = Brush.radialGradient(
          colors = listOf(topLeftBloom, Color.Transparent),
          center = Offset(size.width * 0.12f, size.height * 0.06f),
          radius = (size.width * 0.85f).coerceAtLeast(120f)
        )
        val rightRadial = Brush.radialGradient(
          colors = listOf(topRightBloom, Color.Transparent),
          center = Offset(size.width * 0.92f, size.height * 0.18f),
          radius = (size.width * 0.75f).coerceAtLeast(120f)
        )
        onDrawBehind {
          drawRect(brush = vBrush)
          drawRect(brush = leftRadial)
          drawRect(brush = rightRadial)
        }
      },
    content = content
  )
}

/**
 * Neumorphic 3D Raised Card Modifier (drop-in replacement for all iosFrostedGlassCard surfaces).
 */
@Composable
fun Modifier.iosFrostedGlassCard(
  accentColor: Color = LocalNeumorphicColors.current.primaryAccent,
  shape: Shape = IosSharpCardShape,
  borderWidth: Dp = 1.dp,
  borderAlpha: Float = 0.38f
): Modifier {
  return this.neumorphicExtruded(
    shape = shape,
    elevation = 5.5.dp,
    blurRadius = 11.dp,
    accentTint = accentColor,
    accentTintAlpha = 0.035f,
    showBorder = borderWidth > 0.dp,
    borderAlpha = borderAlpha
  )
}

/**
 * Neumorphic Executive Hero Container — pure monochromatic ui-neumorphism 3D clay extrusion.
 */
@Composable
fun EnterpriseMeshHeroContainer(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 22.dp,
  primaryGlowColor: Color = LocalNeumorphicColors.current.primaryAccent,
  secondaryGlowColor: Color = LocalNeumorphicColors.current.secondaryAccent,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  content: @Composable BoxScope.() -> Unit
) {
  val neu = LocalNeumorphicColors.current
  val clampedRadius = min(cornerRadius.value, 24f).coerceAtLeast(16f).dp
  val shape = IosSharpSquircleShape(clampedRadius, sharpnessBias = 0.74f)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .neumorphicExtruded(
        shape = shape,
        elevation = 6.5.dp,
        blurRadius = 13.dp,
        showBorder = true,
        borderAlpha = 0.42f,
        neu = neu
      )
      .padding(contentPadding),
    content = content
  )
}

/**
 * Precision 2x2 Executive Control Center Quick-Action Bento Grid.
 * Replaces cramped 4-in-a-row micro-tiles with spacious, balanced 2x2 executive action cards.
 */
@Composable
fun IosControlCenterBentoStrip(
  onLogLeave: () -> Unit,
  onOpenColAudit: () -> Unit,
  onOpenOptimizer: () -> Unit,
  onExportPdf: () -> Unit,
  modifier: Modifier = Modifier
) {
  val actions = LocalFunctionalActionColors.current
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(9.dp)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(IntrinsicSize.Min),
      horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
      IosControlCenterTile(
        icon = Icons.Default.Add,
        title = "Log Leave Entry",
        subtitle = "CL • RH • EL • COL",
        accent = actions.createPrimary,
        onClick = onLogLeave,
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight()
      )
      IosControlCenterTile(
        icon = Icons.Default.FactCheck,
        title = "COL ↔ GH Audit",
        subtitle = "180d FIFO Pairing",
        accent = actions.verifyApprove,
        onClick = onOpenColAudit,
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight()
      )
    }
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(IntrinsicSize.Min),
      horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
      IosControlCenterTile(
        icon = Icons.Default.AutoAwesome,
        title = "AI Bridge Planner",
        subtitle = "10d Statutory Cap",
        accent = actions.aiOptimize,
        onClick = onOpenOptimizer,
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight()
      )
      IosControlCenterTile(
        icon = Icons.Default.PictureAsPdf,
        title = "Official A4 PDF",
        subtitle = "Dean Leave Report",
        accent = actions.exportDocs,
        onClick = onExportPdf,
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight()
      )
    }
  }
}

@Composable
private fun IosControlCenterTile(
  icon: ImageVector,
  title: String,
  subtitle: String,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val neu = LocalNeumorphicColors.current
  val haptics = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val dynamicElevation by animateDpAsState(
    targetValue = if (isPressed) 1.6.dp else 5.5.dp,
    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
    label = "cc_tile_elev"
  )
  val dynamicBlur by animateDpAsState(
    targetValue = if (isPressed) 3.8.dp else 11.dp,
    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
    label = "cc_tile_blur"
  )
  Box(
    modifier = modifier
      .neumorphicPressScale(interactionSource, pressedScale = 0.976f)
      .neumorphicExtruded(
        shape = IosSharpButtonShape,
        elevation = dynamicElevation,
        blurRadius = dynamicBlur,
        accentTint = accent,
        accentTintAlpha = 0.055f,
        borderAlpha = if (isPressed) 0.28f else 0.44f
      )
      .clickable(
        interactionSource = interactionSource,
        indication = null
      ) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onClick()
      }
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 11.dp, vertical = 11.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      // Concentric 3D Neumorphic Icon Housing: carved outer socket + raised 3D jewel orb
      Box(
        modifier = Modifier
          .size(40.dp)
          .neumorphicInset(
            shape = IosSharpButtonShape,
            depth = 2.8.dp,
            blurRadius = 5.5.dp,
            accentTint = accent,
            accentTintAlpha = 0.12f,
            neu = neu
          ),
        contentAlignment = Alignment.Center
      ) {
        Box(
          modifier = Modifier
            .size(30.dp)
            .neumorphicExtruded(
              shape = IosSharpMicroShape,
              elevation = 2.8.dp,
              blurRadius = 5.5.dp,
              surfaceColor = accent,
              borderAlpha = 0.56f,
              neu = neu
            ),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = Color.White,
            modifier = Modifier.size(16.dp)
          )
        }
      }
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp)
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontSize = 12.5.sp,
          lineHeight = 15.sp,
          fontWeight = FontWeight.ExtraBold,
          color = neu.textPrimary,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = subtitle,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 9.5.sp,
          lineHeight = 12.sp,
          fontWeight = FontWeight.Bold,
          color = accent,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis
        )
      }
      Box(
        modifier = Modifier
          .size(24.dp)
          .neumorphicExtruded(
            shape = IosSharpMicroShape,
            elevation = 2.2.dp,
            blurRadius = 4.5.dp,
            accentTint = accent,
            accentTintAlpha = 0.10f,
            borderAlpha = 0.42f,
            neu = neu
          ),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(14.dp)
        )
      }
    }
  }
}

/**
 * Neumorphic Section Header with inset indicator jewel & extruded pill badge.
 */
@Composable
fun EnterpriseSectionHeader(
  indexTag: String,
  title: String,
  subtitle: String? = null,
  badgeText: String? = null,
  badgeColor: Color = LocalNeumorphicColors.current.primaryAccent,
  onBadgeClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val neu = LocalNeumorphicColors.current
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(width = 8.dp, height = 8.dp)
              .clip(IosSharpMicroShape)
              .background(badgeColor)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = indexTag.uppercase(),
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.5.sp,
            lineHeight = 12.sp,
            letterSpacing = 0.4.sp,
            fontWeight = FontWeight.ExtraBold,
            color = badgeColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = (-0.3).sp,
          color = neu.textPrimary,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis
        )
      }

      if (badgeText != null) {
        Spacer(modifier = Modifier.width(10.dp))
        Box(
          modifier = Modifier
            .neumorphicExtruded(
              shape = IosSharpBadgeShape,
              elevation = 3.dp,
              blurRadius = 6.dp,
              accentTint = badgeColor,
              accentTintAlpha = 0.08f,
              borderAlpha = 0.35f
            )
            .then(if (onBadgeClick != null) Modifier.clickable { onBadgeClick() } else Modifier)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
          ) {
            Text(
              text = badgeText,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 9.5.sp,
              lineHeight = 12.sp,
              fontWeight = FontWeight.ExtraBold,
              color = badgeColor,
              maxLines = 1,
              softWrap = false
            )
            if (onBadgeClick != null) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = badgeColor,
                modifier = Modifier.size(13.dp)
              )
            }
          }
        }
      }
    }

    if (!subtitle.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        color = neu.textSecondary,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

/**
 * Neumorphic 3-Pill Live Governance & Telemetry Strip.
 */
@Composable
fun EnterpriseExecutiveStatusStrip(
  pairedColCount: Int,
  totalColCount: Int,
  unusedGhCount: Int,
  onClickAudit: () -> Unit,
  onClickOptimizer: () -> Unit,
  modifier: Modifier = Modifier
) {
  val isFullyPaired = pairedColCount >= totalColCount
  Row(
    modifier = modifier
      .fillMaxWidth()
      .height(IntrinsicSize.Min),
    horizontalArrangement = Arrangement.spacedBy(9.dp)
  ) {
    EnterpriseTelemetryMicroPill(
      icon = Icons.Default.VerifiedUser,
      label = "FR / TN RULES",
      value = "100% COMPLIANT",
      accent = EmeraldOptimal,
      onClick = onClickOptimizer,
      modifier = Modifier
        .weight(1f)
        .fillMaxHeight()
    )
    EnterpriseTelemetryMicroPill(
      icon = Icons.Default.CheckCircle,
      label = "COL ↔ GH AUDIT",
      value = "$pairedColCount/$totalColCount VERIFIED",
      accent = if (isFullyPaired) BadgeColCyan else BadgePlGold,
      onClick = onClickAudit,
      modifier = Modifier
        .weight(1f)
        .fillMaxHeight()
    )
    EnterpriseTelemetryMicroPill(
      icon = Icons.Default.CloudDone,
      label = "UNUSED GH CREDIT",
      value = "$unusedGhCount AVAILABLE",
      accent = BadgePlGold,
      onClick = onClickAudit,
      modifier = Modifier
        .weight(1f)
        .fillMaxHeight()
    )
  }
}

@Composable
private fun EnterpriseTelemetryMicroPill(
  icon: ImageVector,
  label: String,
  value: String,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val neu = LocalNeumorphicColors.current
  Box(
    modifier = modifier
      .neumorphicInset(
        shape = IosSharpButtonShape,
        depth = 3.2.dp,
        blurRadius = 6.5.dp,
        accentTint = accent,
        accentTintAlpha = 0.055f,
        borderColor = accent.copy(alpha = 0.28f)
      )
      .clickable { onClick() }
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 9.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(11.dp)
        )
        Text(
          text = label,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 8.5.sp,
          lineHeight = 11.sp,
          fontWeight = FontWeight.Bold,
          color = neu.textSecondary,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis
        )
      }
      Text(
        text = value,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 10.5.sp,
        lineHeight = 13.sp,
        fontWeight = FontWeight.ExtraBold,
        color = accent,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

/**
 * Unified clinical & executive date formatter that turns raw database ISO strings ("2026-11-23")
 * into scannable human-readable dates ("23 Nov 2026", "MON", "14 Jan → 18 Jan 2026 (Wed–Sun)").
 */
object ClinicalDateFormatter {
  private val friendlyFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
  private val shortMonthDayFormatter = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH)

  fun formatFriendlyDate(dateIso: String): String {
    val clean = dateIso.trim()
    if (clean.length != 10) return dateIso
    return runCatching {
      LocalDate.parse(clean).format(friendlyFormatter)
    }.getOrDefault(dateIso)
  }

  fun formatFriendlyWithDay(dateIso: String): String {
    val clean = dateIso.trim()
    if (clean.length != 10) return dateIso
    return runCatching {
      val ld = LocalDate.parse(clean)
      val dow = ld.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
      "$dow, ${ld.format(friendlyFormatter)}"
    }.getOrDefault(dateIso)
  }

  fun dayOfWeekShort(dateIso: String): String? {
    val clean = dateIso.trim()
    if (clean.length != 10) return null
    return runCatching {
      LocalDate.parse(clean).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase(Locale.ENGLISH)
    }.getOrNull()
  }

  fun formatRangeFriendly(startIso: String, endIso: String): String {
    return runCatching {
      val s = LocalDate.parse(startIso.trim())
      val e = LocalDate.parse(endIso.trim())
      val sDow = s.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
      val eDow = e.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
      if (s == e) {
        "${s.format(friendlyFormatter)} ($sDow)"
      } else if (s.year == e.year) {
        "${s.format(shortMonthDayFormatter)} → ${e.format(friendlyFormatter)} ($sDow–$eDow)"
      } else {
        "${s.format(friendlyFormatter)} → ${e.format(friendlyFormatter)} ($sDow–$eDow)"
      }
    }.getOrElse { "$startIso → $endIso" }
  }
}

/**
 * Neumorphic Card Header Row with concentric 3D inset icon well + raised jewel orb and extruded badge pill.
 */
@Composable
fun ExecutiveCardHeaderRow(
  icon: ImageVector,
  iconAccent: Color,
  title: String,
  subtitle: String? = null,
  badgeText: String? = null,
  badgeAccent: Color = iconAccent,
  onBadgeClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val neu = LocalNeumorphicColors.current
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      // Concentric 3D Neumorphic Icon Housing: carved well + raised inner jewel orb
      Box(
        modifier = Modifier
          .size(42.dp)
          .neumorphicInset(
            shape = IosSharpButtonShape,
            depth = 2.8.dp,
            blurRadius = 5.5.dp,
            accentTint = iconAccent,
            accentTintAlpha = 0.12f
          ),
        contentAlignment = Alignment.Center
      ) {
        Box(
          modifier = Modifier
            .size(31.dp)
            .neumorphicExtruded(
              shape = IosSharpMicroShape,
              elevation = 2.4.dp,
              blurRadius = 4.8.dp,
              accentTint = iconAccent,
              accentTintAlpha = 0.14f,
              borderAlpha = 0.44f,
              neu = neu
            ),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = iconAccent,
            modifier = Modifier.size(18.dp)
          )
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = (-0.2).sp,
          color = neu.textPrimary,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            color = neu.textSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }

    if (!badgeText.isNullOrBlank()) {
      Spacer(modifier = Modifier.width(8.dp))
      Box(
        modifier = Modifier
          .neumorphicExtruded(
            shape = IosSharpBadgeShape,
            elevation = 3.dp,
            blurRadius = 6.dp,
            accentTint = badgeAccent,
            accentTintAlpha = 0.10f,
            borderAlpha = 0.42f
          )
          .then(if (onBadgeClick != null) Modifier.clickable { onBadgeClick() } else Modifier)
      ) {
        Text(
          text = badgeText,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 9.5.sp,
          lineHeight = 12.sp,
          fontWeight = FontWeight.ExtraBold,
          color = badgeAccent,
          maxLines = 1,
          softWrap = false,
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
      }
    }
  }
}

/**
 * 1-Tap Native Material 3 Calendar DatePicker + Deeply Carved Inset Neumorphic ISO Text Field
 * with a 3D Extruded Calendar Keycap button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerOutlinedField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  modifier: Modifier = Modifier,
  showFriendlySupportingText: Boolean = true
) {
  var showCalendarDialog by remember { mutableStateOf(false) }
  val neu = LocalNeumorphicColors.current
  val friendlyHint = remember(value) {
    val clean = value.trim()
    if (clean.length == 10) ClinicalDateFormatter.formatFriendlyWithDay(clean) else null
  }

  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .neumorphicInset(
          shape = IosSharpWellShape,
          depth = 3.4.dp,
          blurRadius = 7.dp
        )
    ) {
      OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.trim()) },
        label = {
          Text(
            text = label,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
        },
        trailingIcon = {
          Box(
            modifier = Modifier
              .padding(end = 6.dp)
              .size(32.dp)
              .neumorphicExtruded(
                shape = IosSharpMicroShape,
                elevation = 2.5.dp,
                blurRadius = 5.dp,
                accentTint = BadgeColCyan,
                accentTintAlpha = 0.12f,
                borderAlpha = 0.44f,
                neu = neu
              )
              .clickable { showCalendarDialog = true },
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.CalendarMonth,
              contentDescription = "Open Calendar Date Picker for $label",
              tint = BadgeColCyan,
              modifier = Modifier.size(17.dp)
            )
          }
        },
        singleLine = true,
        shape = IosSharpWellShape,
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = neu.primaryAccent.copy(alpha = 0.55f),
          unfocusedBorderColor = Color.Transparent,
          focusedContainerColor = Color.Transparent,
          unfocusedContainerColor = Color.Transparent
        ),
        modifier = Modifier.fillMaxWidth()
      )
    }
    if (showFriendlySupportingText && friendlyHint != null) {
      Text(
        text = friendlyHint,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 10.sp,
        color = neu.primaryAccent,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 8.dp)
      )
    }
  }

  if (showCalendarDialog) {
    val initialMillis = remember(value) {
      runCatching {
        LocalDate.parse(value.trim())
          .atStartOfDay(ZoneOffset.UTC)
          .toInstant()
          .toEpochMilli()
      }.getOrElse {
        LocalDate.of(2026, 11, 23)
          .atStartOfDay(ZoneOffset.UTC)
          .toInstant()
          .toEpochMilli()
      }
    }
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
      onDismissRequest = { showCalendarDialog = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              val pickedDate = Instant.ofEpochMilli(millis)
                .atZone(ZoneOffset.UTC)
                .toLocalDate()
              onValueChange(pickedDate.toString())
            }
            showCalendarDialog = false
          }
        ) {
          Text("Select Date", fontWeight = FontWeight.Bold, color = neu.primaryAccent)
        }
      },
      dismissButton = {
        TextButton(onClick = { showCalendarDialog = false }) {
          Text("Cancel")
        }
      }
    ) {
      DatePicker(state = pickerState)
    }
  }
}

/**
 * Tier-3 Progressive Disclosure Accordion Card with Extruded Neumorphic Relief
 * and Concentric 3D Icon Well + Extruded Keycap Chevron.
 */
@Composable
fun ExecutiveCollapsibleAccordionCard(
  icon: ImageVector,
  accent: Color,
  title: String,
  subtitle: String,
  badgeText: String,
  initiallyExpanded: Boolean = false,
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit
) {
  var expanded by remember { mutableStateOf(initiallyExpanded) }
  val neu = LocalNeumorphicColors.current
  val haptics = LocalHapticFeedback.current
  val chevronRotation by animateFloatAsState(
    targetValue = if (expanded) 180f else 0f,
    animationSpec = spring(
      dampingRatio = 0.74f,
      stiffness = Spring.StiffnessMediumLow
    ),
    label = "accordion_chevron_rot"
  )
  val cardElevation by animateDpAsState(
    targetValue = if (expanded) 6.5.dp else 4.8.dp,
    animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
    label = "accordion_card_elev"
  )
  val cardBlur by animateDpAsState(
    targetValue = if (expanded) 13.dp else 9.5.dp,
    animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
    label = "accordion_card_blur"
  )

  Box(
    modifier = modifier
      .fillMaxWidth()
      .neumorphicExtruded(
        shape = IosSharpCardShape,
        elevation = cardElevation,
        blurRadius = cardBlur,
        accentTint = accent,
        accentTintAlpha = 0.045f,
        borderAlpha = if (expanded) 0.46f else 0.30f
      )
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            expanded = !expanded
          }
          .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .neumorphicInset(
                shape = IosSharpButtonShape,
                depth = 2.6.dp,
                blurRadius = 5.2.dp,
                accentTint = accent,
                accentTintAlpha = 0.12f
              ),
            contentAlignment = Alignment.Center
          ) {
            Box(
              modifier = Modifier
                .size(29.dp)
                .neumorphicExtruded(
                  shape = IosSharpMicroShape,
                  elevation = 2.2.dp,
                  blurRadius = 4.4.dp,
                  accentTint = accent,
                  accentTintAlpha = 0.14f,
                  borderAlpha = 0.42f,
                  neu = neu
                ),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(16.dp)
              )
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.ExtraBold,
              color = neu.textPrimary,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodySmall,
              fontSize = 11.sp,
              color = neu.textSecondary,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
          Box(
            modifier = Modifier
              .neumorphicInset(
                shape = IosSharpBadgeShape,
                depth = 2.4.dp,
                blurRadius = 4.8.dp,
                accentTint = accent,
                accentTintAlpha = 0.11f
              )
          ) {
            Text(
              text = badgeText,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold,
              color = accent,
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
          }
          Box(
            modifier = Modifier
              .size(28.dp)
              .neumorphicExtruded(
                shape = IosSharpMicroShape,
                elevation = 2.4.dp,
                blurRadius = 4.8.dp,
                accentTint = accent,
                accentTintAlpha = if (expanded) 0.14f else 0.05f,
                borderAlpha = 0.40f,
                neu = neu
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.ExpandMore,
              contentDescription = if (expanded) "Collapse" else "Expand",
              tint = if (expanded) accent else neu.textSecondary,
              modifier = Modifier
                .size(17.dp)
                .graphicsLayer { rotationZ = chevronRotation }
            )
          }
        }
      }

      AnimatedVisibility(
        visible = expanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
          content = content
        )
      }
    }
  }
}

/**
 * Executive Neumorphic Dialog Header with a concentric 3D inset icon badge, primary title, and monospace subtitle.
 */
@Composable
fun ExecutiveDialogHeader(
  icon: ImageVector,
  accent: Color,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier
) {
  val neu = LocalNeumorphicColors.current
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Box(
      modifier = Modifier
        .size(42.dp)
        .neumorphicInset(
          shape = IosSharpButtonShape,
          depth = 2.8.dp,
          blurRadius = 5.5.dp,
          accentTint = accent,
          accentTintAlpha = 0.14f
        ),
      contentAlignment = Alignment.Center
    ) {
      Box(
        modifier = Modifier
          .size(31.dp)
          .neumorphicExtruded(
            shape = IosSharpMicroShape,
            elevation = 2.4.dp,
            blurRadius = 4.8.dp,
            accentTint = accent,
            accentTintAlpha = 0.16f,
            borderAlpha = 0.45f,
            neu = neu
          ),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = accent,
          modifier = Modifier.size(18.dp)
        )
      }
    }

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.ExtraBold,
        color = neu.textPrimary,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = accent,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}
