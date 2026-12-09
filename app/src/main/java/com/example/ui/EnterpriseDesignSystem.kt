package com.example.ui

import android.graphics.BlurMaskFilter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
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
 * Core ui-neumorphism 3D Extruded / Raised Soft-UI Modifier (https://akaspanion.github.io/ui-neumorphism/).
 * Renders dual opposite directional soft shadows (top-left bright specular highlight + bottom-right deep ambient shadow)
 * outside the shape bounds, plus a dynamic size-aware 145-degree convex dome surface gradient and a directional
 * 3D bevel rim (bright top-left light edge -> deep bottom-right shadow edge).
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
  // Authentic ui-neumorphism: standard cards & pills stay pure monochromatic clay (neu.surfaceRaised)
  // so top-left #FFFFFF highlights and bottom-right cool-slate shadows create genuine physical relief.
  val baseFill = if (isVividFill) {
    surfaceColor!!
  } else if (accentTint != null && accentTintAlpha > 0.10f) {
    lerp(neu.surfaceRaised, accentTint, (accentTintAlpha * 0.35f).coerceIn(0f, 0.08f))
  } else {
    surfaceColor ?: neu.surfaceRaised
  }
  val topLeftConvex = if (isVividFill) {
    lerp(baseFill, Color.White, 0.24f)
  } else {
    lerp(baseFill, neu.bevelHighlight, if (neu.isDark) 0.26f else 0.55f)
  }
  val bottomRightConvex = if (isVividFill) {
    lerp(baseFill, Color.Black, 0.20f)
  } else {
    lerp(baseFill, neu.darkShadow, if (neu.isDark) 0.22f else 0.16f)
  }
  val rimStart = if (isVividFill) {
    Color.White.copy(alpha = 0.78f)
  } else {
    neu.lightShadow.copy(alpha = if (neu.isDark) 0.72f else 0.96f)
  }
  val rimMid = if (isVividFill) {
    baseFill.copy(alpha = 0.35f)
  } else {
    neu.lightShadow.copy(alpha = if (neu.isDark) 0.18f else 0.38f)
  }
  val rimEnd = if (isVividFill) {
    Color.Black.copy(alpha = 0.32f)
  } else {
    neu.darkShadow.copy(alpha = if (neu.isDark) 0.48f else 0.26f)
  }
  val castDarkShadow = if (isVividFill) {
    lerp(neu.darkShadow, baseFill, 0.32f).copy(alpha = if (neu.isDark) 0.90f else 0.80f)
  } else {
    neu.darkShadow.copy(alpha = if (neu.isDark) 0.94f else 0.86f)
  }
  val castLightShadow = neu.lightShadow.copy(alpha = if (neu.isDark) 0.80f else 0.98f)

  return this
    .drawWithCache {
      val offsetPx = (elevation.toPx() * 1.05f)
      val blurPx = (blurRadius.toPx() * 1.22f)
      val outline = shape.createOutline(size, layoutDirection, this)
      val composePath = outlineToComposePath(outline)
      val androidPath = composePath.asAndroidPath()
      val lightPaint = makeBlurPaint(castLightShadow, blurPx * 0.95f)
      val darkPaint = makeBlurPaint(castDarkShadow, blurPx)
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
        colors = listOf(rimStart, rimMid, rimEnd),
        start = Offset.Zero,
        end = endOffset
      )
      val rimStrokeWidth = (if (isVividFill) 1.2.dp else 1.15.dp).toPx()

      onDrawBehind {
        // 1. Deep 135-Degree Dual Opposing Cast Shadows (Top-Left Specular Bloom + Bottom-Right Ambient Drop)
        drawIntoCanvas { canvas ->
          val nc = canvas.nativeCanvas
          nc.save()
          nc.translate(-offsetPx, -offsetPx)
          nc.drawPath(androidPath, lightPaint)
          nc.restore()

          nc.save()
          nc.translate(offsetPx, offsetPx)
          nc.drawPath(androidPath, darkPaint)
          nc.restore()
        }

        // 2. 135-Degree 3D Convex Dome Surface Fill
        drawPath(
          path = composePath,
          brush = convexSurfaceBrush
        )

        // 3. Monochromatic Sculpted 3D Bevel Rim (Top-Left Specular White -> Bottom-Right Soft Shadow)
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
 * Renders a deep, physically pressed concave cushion well with dual inner cast shadows
 * (top-left inner dark shadow + bottom-right pure #FFFFFF specular catch-light) and a soft inner lip rim.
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
  val innerRimTopLeft = neu.darkShadow.copy(alpha = if (neu.isDark) 0.72f else 0.52f)
  val innerRimBottomRight = neu.lightShadow.copy(alpha = if (neu.isDark) 0.68f else 0.98f)

  return this
    .clip(shape)
    .drawWithCache {
      val isMicroWell = size.minDimension <= 36.dp.toPx()
      val offsetPx = (depth.toPx() * if (isMicroWell) 0.85f else 1.08f)
      val blurPx = (blurRadius.toPx() * if (isMicroWell) 0.92f else 1.20f)
      val outline = shape.createOutline(size, layoutDirection, this)
      val holePath = outlineToComposePath(outline)
      val pad = (blurPx * 2f) + offsetPx + 24f
      val outerRect = Path().apply {
        addRect(Rect(-pad, -pad, size.width + pad, size.height + pad))
      }
      val ringPath = Path.combine(PathOperation.Difference, outerRect, holePath)
      val androidRing = ringPath.asAndroidPath()
      val darkAlpha = if (isMicroWell) {
        if (neu.isDark) 0.76f else 0.66f
      } else {
        if (neu.isDark) 0.92f else 0.86f
      }
      val lightAlpha = if (isMicroWell) {
        if (neu.isDark) 0.68f else 0.95f
      } else {
        if (neu.isDark) 0.85f else 1.0f
      }
      val darkPaint = makeBlurPaint(neu.darkShadow.copy(alpha = darkAlpha), blurPx)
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
        colors = listOf(innerRimTopLeft, Color.Transparent, innerRimBottomRight),
        start = Offset.Zero,
        end = endOffset
      )

      onDrawBehind {
        // 1. Concave 135-Degree Recessed Cushion Fill
        drawPath(
          path = holePath,
          brush = concaveSurfaceBrush
        )

        // 2. Deep Dual Inner Cast Shadows (Top-Left Dark Wall + Bottom-Right Pure White Specular Catch-Light)
        drawIntoCanvas { canvas ->
          canvas.save()
          canvas.clipPath(holePath)
          val nc = canvas.nativeCanvas
          nc.save()
          nc.translate(offsetPx, offsetPx)
          nc.drawPath(androidRing, darkPaint)
          nc.restore()

          nc.save()
          nc.translate(-offsetPx, -offsetPx)
          nc.drawPath(androidRing, lightPaint)
          nc.restore()
          canvas.restore()
        }

        // 3. Carved Inner Lip Rim (Directional Etched Groove)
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
 * Tactile 3D Neumorphic Checkbox (Carved Inset Square Well when unchecked -> Extruded 3D Jewel Keycap when checked).
 */
@Composable
fun NeumorphicCheckbox(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  accentColor: Color = LocalNeumorphicColors.current.primaryAccent
) {
  val neu = LocalNeumorphicColors.current
  Box(
    modifier = modifier
      .size(26.dp)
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
      .clickable { onCheckedChange(!checked) },
    contentAlignment = Alignment.Center
  ) {
    if (checked) {
      Icon(
        imageVector = Icons.Default.CheckCircle,
        contentDescription = "Checked",
        tint = Color.White,
        modifier = Modifier.size(16.dp)
      )
    } else {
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
 * Reusable Neumorphic Soft-UI 3D Pill/Track Linear Progress Bar (Carved 3D Inset trough + Convex 3D Glowing Fill).
 */
@Composable
fun NeumorphicLinearProgress(
  progress: Float,
  accentColor: Color,
  modifier: Modifier = Modifier,
  height: Dp = 10.dp
) {
  val clamped = progress.coerceIn(0f, 1f)
  val topGloss = lerp(accentColor, Color.White, 0.34f)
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
    if (clamped > 0.01f) {
      Box(
        modifier = Modifier
          .fillMaxWidth(clamped.coerceAtLeast(0.05f))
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
            color = Color.White.copy(alpha = 0.45f),
            shape = IosSharpMicroShape
          )
      )
    }
  }
}

/**
 * Standardized Tactile 3D Neumorphic Functional Action Keycap Button.
 * Guarantees that every button performing the same functional role across the app shares
 * the exact same jewel-tone fill, 3D convex dome sheen, dual cast shadow, and crisp white text.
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
  val roleColor = actions.colorFor(role)
  val fillColor = if (enabled) roleColor else neu.surfaceInset
  val contentColor = if (enabled) Color.White else neu.textSecondary.copy(alpha = 0.65f)

  Box(
    modifier = modifier
      .height(if (compact) 38.dp else 48.dp)
      .then(
        if (enabled) {
          Modifier
            .neumorphicExtruded(
              shape = IosSharpButtonShape,
              elevation = if (compact) 4.dp else 5.5.dp,
              blurRadius = if (compact) 8.dp else 11.dp,
              surfaceColor = fillColor,
              showBorder = true,
              borderAlpha = 0.55f,
              neu = neu
            )
            .clickable(onClick = onClick)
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
 * Reusable ui-neumorphism Tactile 3D Soft-UI Switch (Carved Inset Track + 3D Extruded Dome Thumb with LED indicator dot).
 */
@Composable
fun NeumorphicSwitch(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  accentColor: Color = LocalNeumorphicColors.current.primaryAccent
) {
  val neu = LocalNeumorphicColors.current
  val thumbOffset by animateDpAsState(
    targetValue = if (checked) 23.dp else 3.dp,
    animationSpec = spring(),
    label = "neu_switch_offset"
  )
  val trackBg by animateColorAsState(
    targetValue = if (checked) lerp(neu.surfaceInset, accentColor, 0.28f) else neu.surfaceInset,
    animationSpec = spring(),
    label = "neu_switch_bg"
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
      .clickable { onCheckedChange(!checked) },
    contentAlignment = Alignment.CenterStart
  ) {
    Box(
      modifier = Modifier
        .offset(x = thumbOffset)
        .size(24.dp)
        .neumorphicExtruded(
          shape = CircleShape,
          elevation = 2.5.dp,
          blurRadius = 5.dp,
          surfaceColor = if (checked) accentColor else neu.surfaceRaised,
          showBorder = true,
          borderAlpha = 0.55f
        ),
      contentAlignment = Alignment.Center
    ) {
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
  Box(
    modifier = modifier
      .neumorphicExtruded(
        shape = IosSharpButtonShape,
        elevation = 5.5.dp,
        blurRadius = 11.dp,
        accentTint = accent,
        accentTintAlpha = 0.055f,
        borderAlpha = 0.42f
      )
      .clickable { onClick() }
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
  Box(
    modifier = modifier
      .fillMaxWidth()
      .neumorphicExtruded(
        shape = IosSharpCardShape,
        elevation = if (expanded) 6.5.dp else 4.8.dp,
        blurRadius = if (expanded) 13.dp else 9.5.dp,
        accentTint = accent,
        accentTintAlpha = 0.045f,
        borderAlpha = if (expanded) 0.44f else 0.30f
      )
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable { expanded = !expanded }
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
              imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
              contentDescription = if (expanded) "Collapse" else "Expand",
              tint = if (expanded) accent else neu.textSecondary,
              modifier = Modifier.size(17.dp)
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
