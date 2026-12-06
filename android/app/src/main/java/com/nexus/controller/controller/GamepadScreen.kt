package com.nexus.controller.controller

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.controller.haptics.HapticControlEvent
import com.nexus.controller.haptics.NexusHapticEngine
import com.nexus.controller.networking.ConnectionStatus
import com.nexus.controller.networking.ConnectionTelemetry
import com.nexus.controller.profiles.ControllerProfile
import com.nexus.controller.themes.NexusPalette
import kotlin.math.hypot

@Composable
fun GamepadScreen(
    profile: ControllerProfile,
    palette: NexusPalette,
    telemetry: ConnectionTelemetry,
    batteryPercent: Int,
    isCharging: Boolean,
    hapticEngine: NexusHapticEngine,
    onStateChanged: (GamepadState) -> Unit,
    onOpenMenu: (String) -> Unit
) {
    var pressedMask by remember { mutableIntStateOf(0) }
    var lx by remember { mutableFloatStateOf(0f) }
    var ly by remember { mutableFloatStateOf(0f) }
    var rx by remember { mutableFloatStateOf(0f) }
    var ry by remember { mutableFloatStateOf(0f) }
    var lt by remember { mutableFloatStateOf(0f) }
    var rt by remember { mutableFloatStateOf(0f) }

    fun emitState() {
        onStateChanged(GamepadState(pressedMask, lx, ly, rx, ry, lt, rt))
    }

    fun setButton(rawMask: Int, down: Boolean, haptic: HapticControlEvent) {
        val mapped = profile.mapping.resolveMask(rawMask)
        val next = if (down) (pressedMask or mapped) else (pressedMask and mapped.inv())
        if (next != pressedMask) {
            pressedMask = next
            if (down) hapticEngine.trigger(haptic, profile.haptics)
            emitState()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(10.dp)
    ) {
        // Top Shoulder Row (LB/LT — Center HUD — RT/RB)
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TactilePillButton("LB", palette, (pressedMask and XboxButtonMask.LB) != 0) {
                    setButton(XboxButtonMask.LB, it, HapticControlEvent.BUMPER)
                }
                AnalogTriggerSlider("LT", palette, lt) { raw ->
                    val processed = AnalogMathEngine.processTrigger(raw, profile.leftTrigger)
                    if (lt == 0f && processed > 0.1f) hapticEngine.trigger(HapticControlEvent.TRIGGER, profile.haptics)
                    lt = processed
                    emitState()
                }
            }

            // Center NEXUS HUD
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.glassSurface)
                    .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("NEXUS", color = palette.accent, fontWeight = FontWeight.Black, fontSize = 14.sp)
                Text(
                    when (telemetry.status) {
                        ConnectionStatus.CONNECTED -> "LIVE ${telemetry.latencyMs.toInt()}ms"
                        else -> telemetry.status.name
                    },
                    color = if (telemetry.status == ConnectionStatus.CONNECTED) Color(0xFF00E676) else palette.textMuted,
                    fontSize = 11.sp
                )
                Text("${batteryPercent}%${if (isCharging) "+" else ""}", color = if (batteryPercent <= 15) Color(0xFFFF5252) else palette.textPrimary, fontSize = 11.sp)
                TextButton(onClick = { onOpenMenu("connect") }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("Wi-Fi", color = palette.accent, fontSize = 11.sp) }
                TextButton(onClick = { onOpenMenu("calibration") }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("Tune", color = palette.textPrimary, fontSize = 11.sp) }
                TextButton(onClick = { onOpenMenu("haptics") }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("Haptics", color = palette.textPrimary, fontSize = 11.sp) }
                TextButton(onClick = { onOpenMenu("themes") }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("Theme", color = palette.textPrimary, fontSize = 11.sp) }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnalogTriggerSlider("RT", palette, rt) { raw ->
                    val processed = AnalogMathEngine.processTrigger(raw, profile.rightTrigger)
                    if (rt == 0f && processed > 0.1f) hapticEngine.trigger(HapticControlEvent.TRIGGER, profile.haptics)
                    rt = processed
                    emitState()
                }
                TactilePillButton("RB", palette, (pressedMask and XboxButtonMask.RB) != 0) {
                    setButton(XboxButtonMask.RB, it, HapticControlEvent.BUMPER)
                }
            }
        }

        // Left Analog Stick & D-Pad
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnalogThumbstick(
                size = (138 * profile.landscapeLayout.joystickScale).dp,
                palette = palette,
                stickConfig = profile.leftStick,
                onStickChange = { x, y -> lx = x; ly = y; emitState() }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TactileRoundButton("L3", 40.dp, palette, (pressedMask and XboxButtonMask.L3) != 0) {
                    setButton(XboxButtonMask.L3, it, HapticControlEvent.STICK_CLICK)
                }
                TactileRoundButton("VIEW", 46.dp, palette, (pressedMask and XboxButtonMask.BACK) != 0) {
                    setButton(XboxButtonMask.BACK, it, HapticControlEvent.MENU_INTERACTION)
                }
            }
        }

        // D-Pad Cluster
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 185.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TactileRoundButton("▲", 42.dp, palette, (pressedMask and XboxButtonMask.DPAD_UP) != 0) {
                setButton(XboxButtonMask.DPAD_UP, it, HapticControlEvent.DPAD)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                TactileRoundButton("◀", 42.dp, palette, (pressedMask and XboxButtonMask.DPAD_LEFT) != 0) {
                    setButton(XboxButtonMask.DPAD_LEFT, it, HapticControlEvent.DPAD)
                }
                TactileRoundButton("▶", 42.dp, palette, (pressedMask and XboxButtonMask.DPAD_RIGHT) != 0) {
                    setButton(XboxButtonMask.DPAD_RIGHT, it, HapticControlEvent.DPAD)
                }
            }
            TactileRoundButton("▼", 42.dp, palette, (pressedMask and XboxButtonMask.DPAD_DOWN) != 0) {
                setButton(XboxButtonMask.DPAD_DOWN, it, HapticControlEvent.DPAD)
            }
        }

        // Right Stick
        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 185.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnalogThumbstick(
                size = (128 * profile.landscapeLayout.joystickScale).dp,
                palette = palette,
                stickConfig = profile.rightStick,
                onStickChange = { x, y -> rx = x; ry = y; emitState() }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TactileRoundButton("MENU", 46.dp, palette, (pressedMask and XboxButtonMask.START) != 0) {
                    setButton(XboxButtonMask.START, it, HapticControlEvent.MENU_INTERACTION)
                }
                TactileRoundButton("R3", 40.dp, palette, (pressedMask and XboxButtonMask.R3) != 0) {
                    setButton(XboxButtonMask.R3, it, HapticControlEvent.STICK_CLICK)
                }
            }
        }

        // A / B / X / Y Face Buttons
        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 22.dp, bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TactileRoundButton("Y", 54.dp, palette, (pressedMask and XboxButtonMask.Y) != 0, Color(0xFFFFC107)) {
                setButton(XboxButtonMask.Y, it, HapticControlEvent.BUTTON_Y)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(38.dp)) {
                TactileRoundButton("X", 54.dp, palette, (pressedMask and XboxButtonMask.X) != 0, Color(0xFF2196F3)) {
                    setButton(XboxButtonMask.X, it, HapticControlEvent.BUTTON_X)
                }
                TactileRoundButton("B", 54.dp, palette, (pressedMask and XboxButtonMask.B) != 0, Color(0xFFF44336)) {
                    setButton(XboxButtonMask.B, it, HapticControlEvent.BUTTON_B)
                }
            }
            TactileRoundButton("A", 54.dp, palette, (pressedMask and XboxButtonMask.A) != 0, Color(0xFF4CAF50)) {
                setButton(XboxButtonMask.A, it, HapticControlEvent.BUTTON_A)
            }
        }
    }
}

@Composable
fun AnalogThumbstick(
    size: Dp,
    palette: NexusPalette,
    stickConfig: StickConfig,
    onStickChange: (Float, Float) -> Unit
) {
    var knobX by remember { mutableFloatStateOf(0f) }
    var knobY by remember { mutableFloatStateOf(0f) }

    Canvas(
        modifier = Modifier
            .size(size)
            .pointerInput(stickConfig) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(this.size.width / 2f, this.size.height / 2f)
                    val radius = (this.size.width / 2f) * 0.8f

                    fun update(pos: Offset) {
                        val dx = ((pos.x - center.x) / radius).coerceIn(-1f, 1f)
                        val dy = (-(pos.y - center.y) / radius).coerceIn(-1f, 1f)
                        val (px, py) = AnalogMathEngine.processStick(dx, dy, knobX, knobY, true, stickConfig)
                        knobX = px; knobY = py
                        onStickChange(px, py)
                    }

                    update(down.position)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        update(change.position)
                    }
                    knobX = 0f; knobY = 0f
                    onStickChange(0f, 0f)
                }
            }
    ) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension / 2f
        drawCircle(color = palette.glassSurface, radius = r, center = c)
        drawCircle(color = palette.border, radius = r, center = c, style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
        val knobCenter = Offset(c.x + knobX * r * 0.65f, c.y - knobY * r * 0.65f)
        drawCircle(color = palette.accent, radius = r * 0.36f, center = knobCenter)
    }
}

@Composable
fun AnalogTriggerSlider(label: String, palette: NexusPalette, value: Float, onRawChange: (Float) -> Unit) {
    Box(
        modifier = Modifier
            .width(84.dp).height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.glassSurface)
            .border(1.dp, if (value > 0.05f) palette.accent else palette.border, RoundedCornerShape(10.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onRawChange((down.position.x / size.width).coerceIn(0f, 1f))
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        onRawChange((ch.position.x / size.width).coerceIn(0f, 1f))
                    }
                    onRawChange(0f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text("$label ${(value * 100).toInt()}%", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
fun TactilePillButton(label: String, palette: NexusPalette, pressed: Boolean, onPressChanged: (Boolean) -> Unit) {
    Box(
        modifier = Modifier
            .width(68.dp).height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (pressed) palette.accent else palette.glassSurface)
            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onPressChanged(true)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                    }
                    onPressChanged(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (pressed) palette.background else palette.textPrimary, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun TactileRoundButton(
    label: String,
    size: Dp,
    palette: NexusPalette,
    pressed: Boolean,
    accentOverride: Color? = null,
    onPressChanged: (Boolean) -> Unit
) {
    val activeColor = accentOverride ?: palette.accent
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (pressed) activeColor else palette.glassSurface)
            .border(1.5.dp, if (pressed) activeColor else palette.border, CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onPressChanged(true)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                    }
                    onPressChanged(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (pressed) Color.Black else palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}
