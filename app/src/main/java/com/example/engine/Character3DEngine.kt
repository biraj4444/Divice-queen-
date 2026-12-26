package com.example.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.data.model.AccessoryType
import com.example.data.model.CharacterBehaviorMode
import com.example.data.model.CharacterKind
import com.example.data.model.LiveCharacterConfig
import com.example.data.model.ModelArchetype
import com.example.data.model.MotionMode
import com.example.data.model.PropType
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class Vec3(val x: Float, val y: Float, val z: Float)

data class SparkParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    var maxLife: Float,
    var radius: Float,
    var color: Int
)

/**
 * Shared real-time 2.5D/3D procedural character, soccer ball physics, signature hero/music acts,
 * sleep mode, gravity fall on device rotation, teleport portals, and animated sticker engine.
 */
class Character3DEngine {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    // Simulation state
    var simTime = 0f
        private set
    private var runnerPhase = 0f
    private var wanderX = 0f // normalized -1..1 within stage width
    private var wanderDir = 1f
    private var reactionTimer = 0f
    private var reactionBanner = ""
    private var reactionFlipAngle = 0f

    // Gravity fall physics (rotation drop)
    private var fallActive = false
    private var fallY = 0f // negative = high in air, 0 = floor
    private var fallVy = 0f
    private var fallSpin = 0f
    private var fallBounces = 0

    // Teleport portal pulse
    private var teleportPulse = 0f

    // Cross-screen dash
    private var dashActive = false
    private var dashProgress = 0f

    // Beat pulse (0..1)
    private var beatPulse = 0f
    val currentBeatPulse: Float get() = beatPulse

    // Football physics relative to character
    private var ballX = 0.25f
    private var ballY = 0f
    private var ballVx = 0.35f
    private var ballVy = 0f
    private var ballSpin = 0f
    private var kickCooldown = 0f

    // Tilt velocity offset
    private var smoothTiltX = 0f
    private var smoothTiltY = 0f

    private val particles = mutableListOf<SparkParticle>()

    private var cachedFrameKey = ""
    private var cachedFrames: List<Bitmap> = emptyList()

    fun triggerReaction(label: String = "GOAL! ★", accentColor: Int = Color.parseColor("#C8FF3E")) {
        reactionTimer = 1.45f
        reactionBanner = label
        ballVy = -3.4f
        ballVx = wanderDir * 1.15f
        spawnBurst(wanderX, -0.35f, accentColor, 14)
    }

    fun triggerGravityFall() {
        fallActive = true
        fallY = -1.65f
        fallVy = -0.3f
        fallSpin = 0f
        fallBounces = 0
        reactionTimer = 1.2f
        reactionBanner = "WHOA!"
    }

    fun triggerTeleportFx(accentColor: Int = Color.parseColor("#38E8FF")) {
        teleportPulse = 1.0f
        spawnBurst(0f, -0.3f, accentColor, 18)
        reactionTimer = 1.0f
        reactionBanner = "WARP! ✦"
    }

    fun triggerCrossScreenDash() {
        dashActive = true
        dashProgress = 0f
        wanderDir = if (wanderDir >= 0f) -1f else 1f
        reactionTimer = 1.0f
        reactionBanner = "ZOOM!"
    }

    fun step(
        dtSeconds: Float,
        config: LiveCharacterConfig,
        speedMultiplier: Float = 1f,
        tiltX: Float = 0f,
        tiltY: Float = 0f,
        allowRoaming: Boolean = true,
        isMusicActive: Boolean = false,
        musicBpm: Int = 118,
        behaviorMode: CharacterBehaviorMode = CharacterBehaviorMode.ACTIVE
    ) {
        val dt = dtSeconds.coerceIn(0.001f, 0.05f) * speedMultiplier.coerceIn(0.2f, 2.5f)
        simTime += dt
        smoothTiltX += (tiltX.coerceIn(-1f, 1f) - smoothTiltX) * min(1f, dt * 6f)
        smoothTiltY += (tiltY.coerceIn(-1f, 1f) - smoothTiltY) * min(1f, dt * 6f)

        // Update music beat pulse
        if (isMusicActive) {
            val beatsPerSec = musicBpm.coerceIn(60, 200) / 60f
            val cycle = (simTime * beatsPerSec) % 1f
            beatPulse = max(0f, 1f - cycle * 2.6f)
        } else {
            beatPulse *= 0.88f
        }

        // Decay teleport ring
        if (teleportPulse > 0f) {
            teleportPulse = max(0f, teleportPulse - dt * 1.9f)
        }

        // If sleeping or paused, only run gentle breathing clock
        if (behaviorMode == CharacterBehaviorMode.SLEEP || behaviorMode == CharacterBehaviorMode.PAUSED) {
            runnerPhase += dt * 1.2f
            updateParticles(dt)
            return
        }

        // Handle active gravity fall from device rotation
        if (fallActive) {
            fallVy += 7.5f * dt
            fallY += fallVy * dt
            fallSpin += dt * 540f * if (smoothTiltX >= 0f) 1f else -1f
            if (fallY >= 0f) {
                fallY = 0f
                if (fallBounces < 2 && abs(fallVy) > 1.2f) {
                    fallVy = -fallVy * 0.45f
                    fallBounces++
                    spawnBurst(wanderX, 0f, Color.parseColor("#38E8FF"), 8)
                } else {
                    fallActive = false
                    fallVy = 0f
                    fallSpin = 0f
                    spawnBurst(wanderX, 0f, Color.parseColor("#C8FF3E"), 10)
                }
            }
        }

        // Handle cross-screen dash zoom
        if (dashActive) {
            dashProgress += dt * 1.35f
            wanderX = (-1.15f + dashProgress * 2.3f) * wanderDir
            if (dashProgress >= 1f) {
                dashActive = false
                wanderX = wanderX.coerceIn(-0.6f, 0.6f)
                spawnBurst(wanderX, -0.1f, Color.parseColor("#C8FF3E"), 10)
            }
        }

        // Effective motion: music can boost into dance/guitar groove smoothly
        val motion = if (isMusicActive && config.motionMode == MotionMode.PERCH) MotionMode.DANCE else config.motionMode
        val runSpeed = when (motion) {
            MotionMode.RUN_LOOP -> 1.15f
            MotionMode.FOOTBALL -> 0.85f
            MotionMode.SIUU_GOAL -> 0.72f
            MotionMode.WEB_SWING -> 0.95f
            MotionMode.DANCE -> 0.45f + beatPulse * 0.45f
            MotionMode.GUITAR_PLAY -> 0.3f + beatPulse * 0.25f
            MotionMode.HERO_ENTRY -> 0.25f
            MotionMode.BACKFLIP -> 0.35f
            MotionMode.HOVER_WAVE -> 0.25f
            MotionMode.PERCH -> 0.1f
        }

        runnerPhase += dt * (4.2f + runSpeed * 5f + if (isMusicActive) 2.5f * beatPulse else 0f)

        if (!dashActive) {
            if (allowRoaming && motion != MotionMode.PERCH && motion != MotionMode.DANCE &&
                motion != MotionMode.GUITAR_PLAY && motion != MotionMode.HERO_ENTRY
            ) {
                val tiltPush = smoothTiltX * 0.55f
                wanderX += (wanderDir * runSpeed * 0.42f + tiltPush) * dt
                if (wanderX > 0.72f) {
                    wanderX = 0.72f
                    wanderDir = -1f
                } else if (wanderX < -0.72f) {
                    wanderX = -0.72f
                    wanderDir = 1f
                }
            } else if (!allowRoaming) {
                wanderX *= 0.9f
            } else {
                wanderX += (smoothTiltX * 0.3f - wanderX * 0.8f) * dt
            }
        }

        if (reactionTimer > 0f) {
            reactionTimer = max(0f, reactionTimer - dt)
            reactionFlipAngle += dt * 720f
        } else {
            reactionFlipAngle = 0f
        }

        // Trigger periodic musical notes during Guitar Jam or active music
        if ((motion == MotionMode.GUITAR_PLAY || isMusicActive) && (simTime % 0.65f) < dt * 1.15f) {
            spawnBurst(wanderX + 0.1f, -0.55f, Color.parseColor("#FF4D8D"), 2)
        }

        // Hero Entry landing shockwave burst
        if (motion == MotionMode.HERO_ENTRY && (simTime % 3.2f) in 0.92f..0.98f) {
            spawnBurst(wanderX, -0.02f, Color.parseColor("#38E8FF"), 6)
        }

        // Siuu Goal celebration burst
        if (motion == MotionMode.SIUU_GOAL && (simTime % 2.8f) in 1.28f..1.35f) {
            spawnBurst(wanderX, -0.05f, Color.parseColor("#FFC94A"), 8)
            reactionTimer = 0.85f
            reactionBanner = "SUUUU! ★"
        }

        // Football physics update
        kickCooldown = max(0f, kickCooldown - dt)
        val hasBall = config.prop == PropType.SOCCER_BALL || motion == MotionMode.FOOTBALL || motion == MotionMode.SIUU_GOAL
        if (hasBall) {
            val gravity = 8.4f
            ballVy += gravity * dt
            ballX += (ballVx + smoothTiltX * 0.35f) * dt
            ballY += ballVy * dt
            ballSpin += ballVx * dt * 8f

            if (ballY > 0f) {
                ballY = 0f
                if (abs(ballVy) > 0.8f) {
                    ballVy = -ballVy * 0.62f
                    spawnBurst(ballX, 0f, Color.parseColor("#C8FF3E"), 3)
                } else {
                    ballVy = 0f
                    ballVx *= 0.96f
                }
            }
            val targetLead = wanderDir * 0.34f
            val dist = ballX - targetLead
            if (abs(dist) < 0.16f && kickCooldown <= 0f && (motion == MotionMode.FOOTBALL || motion == MotionMode.SIUU_GOAL)) {
                ballVx = wanderDir * (0.95f + 0.35f * sin(simTime * 2f))
                ballVy = -(2.4f + 0.7f * abs(sin(simTime * 1.7f)))
                kickCooldown = 0.55f
                spawnBurst(ballX, -0.05f, Color.parseColor("#38E8FF"), 6)
            } else if (ballX > 0.88f) {
                ballX = 0.88f
                ballVx = -abs(ballVx) * 0.85f
            } else if (ballX < -0.88f) {
                ballX = -0.88f
                ballVx = abs(ballVx) * 0.85f
            }
            if (abs(ballVx) < 0.12f && ballY == 0f) {
                ballVx += (targetLead - ballX) * dt * 2.4f
            }
        }

        updateParticles(dt)
    }

    private fun updateParticles(dt: Float) {
        val iterator = particles.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            p.life -= dt
            if (p.life <= 0f) {
                iterator.remove()
            } else {
                p.vy += 2.2f * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
            }
        }
    }

    private fun spawnBurst(normX: Float, normY: Float, color: Int, count: Int) {
        if (particles.size > 56) return
        repeat(count) { i ->
            val angle = (i.toFloat() / count) * (2f * PI.toFloat()) + (simTime * 3f)
            val spd = 0.35f + (i % 3) * 0.25f
            particles.add(
                SparkParticle(
                    x = normX,
                    y = normY,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd - 0.55f,
                    life = 0.45f + (i % 4) * 0.12f,
                    maxLife = 0.85f,
                    radius = 0.028f + (i % 3) * 0.014f,
                    color = color
                )
            )
        }
    }

    fun drawCharacter(
        canvas: Canvas,
        config: LiveCharacterConfig,
        centerX: Float,
        groundY: Float,
        unitSize: Float,
        stageHalfWidth: Float = unitSize * 1.4f,
        showShadow: Boolean = true,
        opacity: Float = 1f,
        allowHorizontalRoam: Boolean = true,
        behaviorMode: CharacterBehaviorMode = CharacterBehaviorMode.ACTIVE,
        isMusicActive: Boolean = false
    ) {
        val alphaInt = (opacity.coerceIn(0.15f, 1f) * 255).toInt()
        val primary = parseHexSafe(config.primaryColorHex, Color.parseColor("#C8FF3E"))
        val secondary = parseHexSafe(config.secondaryColorHex, Color.parseColor("#38E8FF"))
        val accent = parseHexSafe(config.accentColorHex, Color.parseColor("#FF4D8D"))

        val effectiveMotion = if (isMusicActive && config.motionMode == MotionMode.PERCH) MotionMode.DANCE else config.motionMode
        val charX = centerX + if (allowHorizontalRoam) wanderX * stageHalfWidth else smoothTiltX * unitSize * 0.18f
        val facing = if (allowHorizontalRoam) wanderDir else if (smoothTiltX >= -0.05f) 1f else -1f

        val isSleeping = behaviorMode == CharacterBehaviorMode.SLEEP
        val bob = computeBobOffset(config, effectiveMotion, isSleeping) * unitSize + (fallY * unitSize * 0.9f)
        val tiltLean = if (isSleeping) 8f else (smoothTiltX * 14f) + (facing * if (effectiveMotion == MotionMode.RUN_LOOP) 9f else 3f)
        val flipAngle = when {
            fallActive -> fallSpin
            effectiveMotion == MotionMode.SIUU_GOAL && (simTime % 2.8f) in 0.72f..1.25f -> ((simTime % 2.8f - 0.72f) / 0.53f) * 180f
            reactionTimer > 0.35f -> reactionFlipAngle
            effectiveMotion == MotionMode.BACKFLIP -> (simTime * 210f) % 360f
            else -> 0f
        }

        // Draw Web Swing energy line anchored high up
        if (!isSleeping && effectiveMotion == MotionMode.WEB_SWING) {
            val webAnchorX = centerX + sin(simTime * 0.9f) * stageHalfWidth * 0.55f
            val webAnchorY = max(12f, groundY - unitSize * 2.2f)
            strokePaint.color = withAlpha(Color.WHITE, (alphaInt * 0.85f).toInt())
            strokePaint.strokeWidth = max(2f, unitSize * 0.03f)
            canvas.drawLine(webAnchorX, webAnchorY, charX + facing * unitSize * 0.14f, groundY - unitSize * 0.62f + bob, strokePaint)
        }

        // Draw Hero Entry shockwave ring
        if (!isSleeping && effectiveMotion == MotionMode.HERO_ENTRY) {
            val phase = simTime % 3.2f
            if (phase in 0.9f..1.9f) {
                val p = (phase - 0.9f) / 1.0f
                strokePaint.color = withAlpha(secondary, ((1f - p) * alphaInt * 0.85f).toInt())
                strokePaint.strokeWidth = max(2f, (1f - p) * unitSize * 0.08f)
                val rx = unitSize * (0.25f + p * 0.95f)
                val ry = rx * 0.22f
                canvas.drawOval(RectF(charX - rx, groundY - ry, charX + rx, groundY + ry), strokePaint)
            }
        }

        // Draw Teleport Portal rings
        if (teleportPulse > 0.01f) {
            val p = 1f - teleportPulse
            strokePaint.color = withAlpha(secondary, (teleportPulse * alphaInt).toInt())
            strokePaint.strokeWidth = max(3f, unitSize * 0.06f * teleportPulse)
            val r = unitSize * (0.35f + p * 0.85f)
            canvas.drawCircle(charX, groundY - unitSize * 0.45f, r, strokePaint)
            strokePaint.color = withAlpha(primary, (teleportPulse * alphaInt * 0.85f).toInt())
            canvas.drawCircle(charX, groundY - unitSize * 0.45f, r * 0.72f, strokePaint)
        }

        // Draw Music Beat Aura Ring when audio is active
        if (isMusicActive && !isSleeping) {
            val auraRingR = unitSize * (0.58f + beatPulse * 0.22f)
            strokePaint.color = withAlpha(accent, (alphaInt * (0.3f + beatPulse * 0.5f)).toInt())
            strokePaint.strokeWidth = max(2f, unitSize * 0.032f)
            canvas.drawCircle(charX, groundY - unitSize * 0.46f + bob, auraRingR, strokePaint)
        }

        // Ground shadow
        if (showShadow) {
            val shadowScale = (1f - (abs(bob) / (unitSize * 0.95f))).coerceIn(0.32f, 1.05f)
            glowPaint.shader = null
            glowPaint.color = Color.argb((alphaInt * 0.38f).toInt(), 4, 8, 18)
            val sw = unitSize * 0.42f * shadowScale
            val sh = unitSize * 0.08f * shadowScale
            canvas.drawOval(RectF(charX - sw, groundY - sh * 0.5f, charX + sw, groundY + sh), glowPaint)
        }

        // Ambient glow
        val auraRadius = unitSize * (0.62f + beatPulse * 0.1f)
        glowPaint.shader = RadialGradient(
            charX,
            groundY - unitSize * 0.45f + bob,
            auraRadius,
            intArrayOf(
                Color.argb((alphaInt * 0.22f).toInt(), Color.red(primary), Color.green(primary), Color.blue(primary)),
                Color.TRANSPARENT
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(charX, groundY - unitSize * 0.45f + bob, auraRadius, glowPaint)
        glowPaint.shader = null

        // Companion orbiting 3D prop
        if (!isSleeping && (config.prop == PropType.MINI_DRONE || config.prop == PropType.STAR_ORB)) {
            drawOrbitingProp3D(canvas, config.prop, charX, groundY - unitSize * 0.68f + bob, unitSize, secondary, accent, alphaInt)
        }

        // Main character body
        canvas.save()
        canvas.translate(charX, groundY - unitSize * 0.48f + bob)
        val scaleBeat = 1f + beatPulse * 0.06f
        canvas.scale(scaleBeat, scaleBeat)
        canvas.rotate(tiltLean + flipAngle)

        val useCustomFrames = (config.kind == CharacterKind.IMAGE_STICKER || config.kind == CharacterKind.VIDEO_SPRITE) &&
            config.stickerFramePaths.isNotEmpty()

        if (useCustomFrames) {
            drawCustomSticker(canvas, config, unitSize, facing, primary, alphaInt)
        } else if (config.archetype == ModelArchetype.VOXEL_CUBE) {
            drawVoxelCube3D(canvas, unitSize, primary, secondary, accent, config.accessory, alphaInt)
        } else {
            drawArticulatedCartoon(canvas, config, effectiveMotion, unitSize, facing, primary, secondary, accent, alphaInt, isSleeping)
        }
        canvas.restore()

        // 3D Soccer Ball
        if (!isSleeping && (config.prop == PropType.SOCCER_BALL || effectiveMotion == MotionMode.FOOTBALL || effectiveMotion == MotionMode.SIUU_GOAL)) {
            val ballScreenX = centerX + if (allowHorizontalRoam) ballX * stageHalfWidth else unitSize * 0.36f * facing
            val ballScreenY = groundY - unitSize * 0.14f + ballY * unitSize * 0.38f
            val ballRadius = unitSize * 0.135f
            if (showShadow) {
                val bShadowScale = (1f + ballY * 0.25f).coerceIn(0.35f, 1f)
                fillPaint.color = Color.argb((alphaInt * 0.34f).toInt(), 0, 0, 0)
                canvas.drawOval(
                    RectF(
                        ballScreenX - ballRadius * bShadowScale,
                        groundY - ballRadius * 0.22f,
                        ballScreenX + ballRadius * bShadowScale,
                        groundY + ballRadius * 0.22f
                    ),
                    fillPaint
                )
            }
            drawSoccerBall3D(canvas, ballScreenX, ballScreenY, ballRadius, primary, ballSpin, alphaInt)
        }

        // Spark particles
        for (p in particles) {
            val ratio = (p.life / p.maxLife).coerceIn(0f, 1f)
            fillPaint.color = Color.argb(
                (alphaInt * ratio).toInt(),
                Color.red(p.color),
                Color.green(p.color),
                Color.blue(p.color)
            )
            val px = centerX + (if (allowHorizontalRoam) p.x * stageHalfWidth else p.x * unitSize)
            val py = groundY + p.y * unitSize * 0.65f
            canvas.drawCircle(px, py, p.radius * unitSize * ratio, fillPaint)
        }

        // Floating Zzz sleep bubbles
        if (isSleeping) {
            val zProgress = (simTime * 0.55f) % 1f
            textPaint.color = withAlpha(secondary, ((1f - zProgress) * alphaInt).toInt())
            textPaint.textSize = (unitSize * 0.19f).coerceAtLeast(14f)
            canvas.drawText("Z", charX + unitSize * 0.28f, groundY - unitSize * (0.95f + zProgress * 0.35f), textPaint)
            val z2 = ((simTime * 0.55f + 0.5f) % 1f)
            textPaint.color = withAlpha(primary, ((1f - z2) * alphaInt).toInt())
            textPaint.textSize = (unitSize * 0.14f).coerceAtLeast(11f)
            canvas.drawText("z", charX + unitSize * 0.42f, groundY - unitSize * (0.85f + z2 * 0.30f), textPaint)
        }

        // Musical note glyph during music sync or Guitar Jam
        if (!isSleeping && (isMusicActive || effectiveMotion == MotionMode.GUITAR_PLAY)) {
            val notePhase = (simTime * 0.9f) % 1f
            textPaint.color = withAlpha(accent, ((1f - notePhase) * alphaInt).toInt())
            textPaint.textSize = (unitSize * 0.22f).coerceAtLeast(14f)
            canvas.drawText("♪", charX - unitSize * 0.36f + sin(simTime * 5f) * 8f, groundY - unitSize * (0.9f + notePhase * 0.45f), textPaint)
            val n2 = (simTime * 0.9f + 0.45f) % 1f
            textPaint.color = withAlpha(primary, ((1f - n2) * alphaInt).toInt())
            canvas.drawText("♫", charX + unitSize * 0.36f + cos(simTime * 4f) * 8f, groundY - unitSize * (0.85f + n2 * 0.42f), textPaint)
        }

        // Reaction popup banner
        if (reactionTimer > 0f && reactionBanner.isNotBlank() && !isSleeping) {
            val popRatio = (reactionTimer / 1.45f).coerceIn(0f, 1f)
            val popY = groundY - unitSize * (1.18f + (1f - popRatio) * 0.28f)
            textPaint.textSize = (unitSize * 0.18f).coerceAtLeast(14f)
            textPaint.color = Color.argb((alphaInt * popRatio).toInt(), Color.red(primary), Color.green(primary), Color.blue(primary))
            canvas.drawText(reactionBanner, charX, popY, textPaint)
        }
    }

    private fun computeBobOffset(config: LiveCharacterConfig, motion: MotionMode, isSleeping: Boolean): Float {
        if (isSleeping) return 0.18f + sin(simTime * 1.9f) * 0.025f
        val b = config.bounceStrength.coerceIn(0.2f, 2f)
        return when (motion) {
            MotionMode.FOOTBALL -> -abs(sin(runnerPhase)) * 0.12f * b
            MotionMode.RUN_LOOP -> -abs(sin(runnerPhase * 1.15f)) * 0.14f * b
            MotionMode.DANCE -> -abs(sin(simTime * 5.2f)) * (0.16f + beatPulse * 0.1f) * b
            MotionMode.GUITAR_PLAY -> -abs(sin(simTime * 4.4f)) * (0.09f + beatPulse * 0.08f) * b
            MotionMode.WEB_SWING -> -0.34f - abs(cos(simTime * 2.1f)) * 0.18f
            MotionMode.HERO_ENTRY -> {
                val phase = simTime % 3.2f
                if (phase < 0.9f) -(1f - phase / 0.9f) * 1.4f else 0.04f * abs(sin(simTime * 2f))
            }
            MotionMode.SIUU_GOAL -> {
                val phase = simTime % 2.8f
                when {
                    phase < 0.7f -> -abs(sin(runnerPhase)) * 0.12f
                    phase < 1.35f -> -sin(((phase - 0.7f) / 0.65f) * PI.toFloat()) * 0.65f
                    else -> -abs(sin(simTime * 3.2f)) * 0.05f
                }
            }
            MotionMode.BACKFLIP -> -abs(sin(simTime * 2.4f)) * 0.28f * b
            MotionMode.HOVER_WAVE -> sin(simTime * 3.1f) * 0.08f * b - 0.14f
            MotionMode.PERCH -> sin(simTime * 1.8f) * 0.02f * b
        }
    }

    private fun drawCustomSticker(
        canvas: Canvas,
        config: LiveCharacterConfig,
        unitSize: Float,
        facing: Float,
        primary: Int,
        alphaInt: Int
    ) {
        val paths = config.stickerFramePaths
        val key = config.stickerFramePathsCsv
        if (key != cachedFrameKey) {
            cachedFrameKey = key
            cachedFrames = paths.mapNotNull { path ->
                runCatching {
                    val file = File(path)
                    if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
                }.getOrNull()
            }
        }
        val frames = cachedFrames
        if (frames.isEmpty()) {
            drawVoxelCube3D(canvas, unitSize, primary, Color.parseColor("#38E8FF"), Color.parseColor("#FF4D8D"), config.accessory, alphaInt)
            return
        }
        val frameIndex = ((simTime * config.frameFps.coerceIn(1, 24)).toInt()) % frames.size
        val bmp = frames[frameIndex]

        val squash = 1f + sin(runnerPhase * 2f) * 0.045f * config.bounceStrength + beatPulse * 0.05f
        val stretch = 1f - sin(runnerPhase * 2f) * 0.035f * config.bounceStrength
        val drawH = unitSize * 0.92f
        val aspect = bmp.width.toFloat() / max(1, bmp.height).toFloat()
        val drawW = drawH * aspect.coerceIn(0.65f, 1.35f)

        canvas.save()
        canvas.scale(if (facing < 0f) -stretch else stretch, squash)
        bitmapPaint.alpha = alphaInt
        val dest = RectF(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f)
        canvas.drawBitmap(bmp, null, dest, bitmapPaint)
        canvas.restore()

        if (config.accessory != AccessoryType.NONE) {
            drawAccessory(canvas, config.accessory, 0f, -drawH * 0.56f, unitSize * 0.42f, primary, Color.parseColor("#FFC94A"), alphaInt)
        }
    }

    private fun drawArticulatedCartoon(
        canvas: Canvas,
        config: LiveCharacterConfig,
        motion: MotionMode,
        unitSize: Float,
        facing: Float,
        primary: Int,
        secondary: Int,
        accent: Int,
        alphaInt: Int,
        isSleeping: Boolean
    ) {
        val isHover = config.archetype == ModelArchetype.CYBER_BOT || config.archetype == ModelArchetype.ASTRO_BUNNY || motion == MotionMode.HOVER_WAVE || motion == MotionMode.WEB_SWING
        val isRunning = motion == MotionMode.RUN_LOOP || motion == MotionMode.FOOTBALL
        val isSiuuArms = motion == MotionMode.SIUU_GOAL && (simTime % 2.8f) >= 1.2f
        val isGuitar = motion == MotionMode.GUITAR_PLAY || config.prop == PropType.GUITAR
        val swing = if (isSleeping) 0f else if (isRunning) sin(runnerPhase) else sin(simTime * 3.8f) * 0.55f

        canvas.save()
        canvas.scale(facing, 1f)

        // Optional hoverboard under feet
        if (!isSleeping && (config.prop == PropType.HOVERBOARD || config.archetype == ModelArchetype.SKATER && motion != MotionMode.GUITAR_PLAY)) {
            val boardY = unitSize * 0.42f
            fillPaint.color = withAlpha(secondary, alphaInt)
            canvas.drawRoundRect(
                RectF(-unitSize * 0.36f, boardY - unitSize * 0.045f, unitSize * 0.36f, boardY + unitSize * 0.045f),
                unitSize * 0.06f, unitSize * 0.06f, fillPaint
            )
            fillPaint.color = withAlpha(accent, (alphaInt * 0.85f).toInt())
            canvas.drawCircle(-unitSize * 0.22f, boardY + unitSize * 0.055f, unitSize * 0.05f, fillPaint)
            canvas.drawCircle(unitSize * 0.22f, boardY + unitSize * 0.055f, unitSize * 0.05f, fillPaint)
        }

        // Legs
        val legLen = unitSize * 0.24f
        val hipY = unitSize * 0.14f
        val backLegAngle = when {
            isSleeping -> -0.95f
            isSiuuArms -> -0.38f
            isHover -> -0.25f
            else -> -swing * 0.7f
        }
        val frontLegAngle = when {
            isSleeping -> 0.85f
            isSiuuArms -> 0.38f
            isHover -> 0.2f
            else -> swing * 0.7f
        }
        drawLimb(canvas, -unitSize * 0.05f, hipY, legLen, backLegAngle, unitSize * 0.11f, darken(secondary, 0.75f), primary, alphaInt, true)

        // Back arm
        val shoulderY = -unitSize * 0.04f
        val armLen = unitSize * 0.22f
        val backArmAngle = when {
            isSiuuArms -> 1.15f
            isGuitar -> -0.75f
            else -> swing * 0.75f
        }
        drawLimb(canvas, -unitSize * 0.12f, shoulderY, armLen, backArmAngle, unitSize * 0.095f, darken(primary, 0.8f), accent, alphaInt, false)

        // Cape for Queenie or Hero Entry
        if (config.archetype == ModelArchetype.QUEENIE || motion == MotionMode.HERO_ENTRY || motion == MotionMode.WEB_SWING) {
            val wave = sin(simTime * 6f) * unitSize * 0.07f
            val capePath = Path().apply {
                moveTo(-unitSize * 0.10f, -unitSize * 0.08f)
                quadTo(-unitSize * 0.44f, unitSize * 0.04f + wave, -unitSize * 0.48f, unitSize * 0.29f - wave)
                lineTo(-unitSize * 0.12f, unitSize * 0.20f)
                close()
            }
            fillPaint.shader = LinearGradient(
                -unitSize * 0.48f, 0f, -unitSize * 0.10f, unitSize * 0.2f,
                withAlpha(accent, alphaInt),
                withAlpha(secondary, alphaInt),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(capePath, fillPaint)
            fillPaint.shader = null
        }

        // Torso
        val bodyW = unitSize * 0.23f
        val bodyH = unitSize * 0.22f
        fillPaint.shader = LinearGradient(
            -bodyW, -bodyH * 0.6f, bodyW, bodyH,
            lighten(primary, 0.2f, alphaInt),
            withAlpha(darken(primary, 0.72f), alphaInt),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(RectF(-bodyW, -unitSize * 0.10f, bodyW, unitSize * 0.20f), bodyW * 0.7f, bodyW * 0.7f, fillPaint)
        fillPaint.shader = null

        fillPaint.color = withAlpha(secondary, alphaInt)
        canvas.drawRoundRect(RectF(-bodyW * 0.45f, -unitSize * 0.04f, bodyW * 0.45f, unitSize * 0.09f), 8f, 8f, fillPaint)

        // Front leg
        drawLimb(canvas, unitSize * 0.06f, hipY, legLen, frontLegAngle, unitSize * 0.11f, secondary, accent, alphaInt, true)

        // Guitar prop drawn across chest during GUITAR_PLAY or GUITAR prop
        if (!isSleeping && isGuitar) {
            drawGuitarProp(canvas, unitSize, secondary, accent, alphaInt)
        }

        // Front arm
        val frontArmAngle = when {
            isSiuuArms -> -1.15f
            isGuitar -> -0.65f + sin(simTime * 14f) * 0.28f
            motion == MotionMode.WEB_SWING -> -2.2f
            motion == MotionMode.HOVER_WAVE -> -1.9f + sin(simTime * 9f) * 0.35f
            else -> -swing * 0.75f
        }
        drawLimb(canvas, unitSize * 0.12f, shoulderY, armLen, frontArmAngle, unitSize * 0.095f, primary, accent, alphaInt, false)

        // Head
        val headY = -unitSize * 0.26f
        val headR = unitSize * 0.22f
        val headColor = if (config.archetype == ModelArchetype.CYBER_BOT) Color.parseColor("#1D253E") else Color.parseColor("#FFE2CA")
        fillPaint.shader = RadialGradient(
            -headR * 0.3f, headY - headR * 0.3f, headR * 1.4f,
            withAlpha(lightenRaw(headColor, 0.25f), alphaInt),
            withAlpha(darken(headColor, 0.75f), alphaInt),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(0f, headY, headR, fillPaint)
        fillPaint.shader = null

        // Eyes (closed peacefully if sleeping)
        val blink = isSleeping || (simTime % 3.6f) > 3.45f
        if (config.archetype == ModelArchetype.CYBER_BOT) {
            fillPaint.color = withAlpha(Color.parseColor("#080D1C"), alphaInt)
            canvas.drawRoundRect(
                RectF(-headR * 0.72f, headY - headR * 0.34f, headR * 0.78f, headY + headR * 0.36f),
                headR * 0.28f, headR * 0.28f, fillPaint
            )
            fillPaint.color = withAlpha(secondary, alphaInt)
            if (blink) {
                canvas.drawRect(-headR * 0.38f, headY - 2f, -headR * 0.05f, headY + 2f, fillPaint)
                canvas.drawRect(headR * 0.15f, headY - 2f, headR * 0.48f, headY + 2f, fillPaint)
            } else {
                canvas.drawCircle(-headR * 0.20f, headY, headR * 0.14f, fillPaint)
                canvas.drawCircle(headR * 0.30f, headY, headR * 0.14f, fillPaint)
            }
        } else {
            fillPaint.color = withAlpha(accent, (alphaInt * 0.42f).toInt())
            canvas.drawCircle(-headR * 0.32f, headY + headR * 0.22f, headR * 0.14f, fillPaint)
            canvas.drawCircle(headR * 0.56f, headY + headR * 0.20f, headR * 0.12f, fillPaint)

            if (config.archetype == ModelArchetype.STRIKER || config.archetype == ModelArchetype.SKATER) {
                val hairPath = Path().apply {
                    moveTo(-headR * 0.85f, headY - headR * 0.18f)
                    quadTo(-headR * 0.2f, headY - headR * 1.42f, headR * 0.78f, headY - headR * 0.65f)
                    quadTo(headR * 0.35f, headY - headR * 0.28f, -headR * 0.85f, headY - headR * 0.18f)
                    close()
                }
                fillPaint.color = withAlpha(secondary, alphaInt)
                canvas.drawPath(hairPath, fillPaint)
            }

            if (blink) {
                strokePaint.color = withAlpha(Color.parseColor("#14192E"), alphaInt)
                strokePaint.strokeWidth = max(2f, headR * 0.12f)
                canvas.drawLine(-headR * 0.12f, headY, headR * 0.10f, headY, strokePaint)
                canvas.drawLine(headR * 0.28f, headY, headR * 0.50f, headY, strokePaint)
            } else {
                fillPaint.color = withAlpha(Color.WHITE, alphaInt)
                canvas.drawCircle(-headR * 0.02f, headY - headR * 0.04f, headR * 0.20f, fillPaint)
                canvas.drawCircle(headR * 0.40f, headY - headR * 0.04f, headR * 0.19f, fillPaint)
                fillPaint.color = withAlpha(Color.parseColor("#12172A"), alphaInt)
                canvas.drawCircle(headR * 0.05f, headY - headR * 0.04f, headR * 0.11f, fillPaint)
                canvas.drawCircle(headR * 0.46f, headY - headR * 0.04f, headR * 0.10f, fillPaint)
                fillPaint.color = withAlpha(Color.WHITE, alphaInt)
                canvas.drawCircle(headR * 0.09f, headY - headR * 0.09f, headR * 0.045f, fillPaint)
                canvas.drawCircle(headR * 0.50f, headY - headR * 0.09f, headR * 0.04f, fillPaint)
            }

            if (!isSleeping && isGuitar) {
                // Singing open mouth
                fillPaint.color = withAlpha(Color.parseColor("#FF4D8D"), alphaInt)
                canvas.drawOval(RectF(headR * 0.14f, headY + headR * 0.14f, headR * 0.36f, headY + headR * 0.34f), fillPaint)
            } else {
                strokePaint.color = withAlpha(Color.parseColor("#1C1D2E"), alphaInt)
                strokePaint.strokeWidth = max(2f, headR * 0.09f)
                val smileRect = RectF(headR * 0.08f, headY + headR * 0.12f, headR * 0.40f, headY + headR * 0.36f)
                canvas.drawArc(smileRect, 15f, 150f, false, strokePaint)
            }
        }

        fillPaint.color = Color.argb((alphaInt * 0.25f).toInt(), 255, 255, 255)
        canvas.drawOval(RectF(-headR * 0.56f, headY - headR * 0.72f, -headR * 0.08f, headY - headR * 0.35f), fillPaint)

        val accessoryToDraw = when {
            config.accessory != AccessoryType.NONE -> config.accessory
            config.archetype == ModelArchetype.ASTRO_BUNNY -> AccessoryType.EARS
            else -> AccessoryType.NONE
        }
        drawAccessory(canvas, accessoryToDraw, 0f, headY - headR * 0.96f, headR * 1.15f, primary, Color.parseColor("#FFC94A"), alphaInt)

        canvas.restore()
    }

    private fun drawGuitarProp(canvas: Canvas, unitSize: Float, neckColor: Int, bodyColor: Int, alphaInt: Int) {
        canvas.save()
        canvas.translate(unitSize * 0.04f, unitSize * 0.04f)
        canvas.rotate(-22f)
        // Guitar neck
        strokePaint.color = withAlpha(Color.parseColor("#FFE2CA"), alphaInt)
        strokePaint.strokeWidth = max(3f, unitSize * 0.055f)
        canvas.drawLine(0f, 0f, unitSize * 0.42f, -unitSize * 0.04f, strokePaint)
        // Guitar body (double circle)
        fillPaint.color = withAlpha(bodyColor, alphaInt)
        canvas.drawCircle(-unitSize * 0.08f, 0f, unitSize * 0.13f, fillPaint)
        canvas.drawCircle(unitSize * 0.05f, 0f, unitSize * 0.095f, fillPaint)
        // Soundhole & trim
        fillPaint.color = withAlpha(Color.parseColor("#12172A"), alphaInt)
        canvas.drawCircle(unitSize * 0.02f, 0f, unitSize * 0.042f, fillPaint)
        fillPaint.color = withAlpha(neckColor, alphaInt)
        canvas.drawRoundRect(RectF(unitSize * 0.40f, -unitSize * 0.08f, unitSize * 0.50f, unitSize * 0.01f), 4f, 4f, fillPaint)
        canvas.restore()
    }

    private fun drawLimb(
        canvas: Canvas,
        pivotX: Float,
        pivotY: Float,
        length: Float,
        angleRad: Float,
        thickness: Float,
        limbColor: Int,
        tipColor: Int,
        alphaInt: Int,
        isLeg: Boolean
    ) {
        canvas.save()
        canvas.translate(pivotX, pivotY)
        canvas.rotate(Math.toDegrees(angleRad.toDouble()).toFloat())
        strokePaint.color = withAlpha(limbColor, alphaInt)
        strokePaint.strokeWidth = thickness
        canvas.drawLine(0f, 0f, 0f, length, strokePaint)

        fillPaint.color = withAlpha(tipColor, alphaInt)
        if (isLeg) {
            canvas.drawRoundRect(
                RectF(-thickness * 0.6f, length - thickness * 0.25f, thickness * 1.1f, length + thickness * 0.55f),
                thickness * 0.35f, thickness * 0.35f, fillPaint
            )
        } else {
            canvas.drawCircle(0f, length, thickness * 0.65f, fillPaint)
        }
        canvas.restore()
    }

    private fun drawAccessory(
        canvas: Canvas,
        accessory: AccessoryType,
        cx: Float,
        topY: Float,
        width: Float,
        primary: Int,
        gold: Int,
        alphaInt: Int
    ) {
        val hover = sin(simTime * 4f) * width * 0.06f
        when (accessory) {
            AccessoryType.CROWN -> {
                val p = Path().apply {
                    moveTo(cx - width * 0.48f, topY + hover)
                    lineTo(cx - width * 0.58f, topY - width * 0.44f + hover)
                    lineTo(cx - width * 0.20f, topY - width * 0.20f + hover)
                    lineTo(cx, topY - width * 0.56f + hover)
                    lineTo(cx + width * 0.20f, topY - width * 0.20f + hover)
                    lineTo(cx + width * 0.58f, topY - width * 0.44f + hover)
                    lineTo(cx + width * 0.48f, topY + hover)
                    close()
                }
                fillPaint.color = withAlpha(gold, alphaInt)
                canvas.drawPath(p, fillPaint)
                fillPaint.color = withAlpha(Color.parseColor("#FF4D8D"), alphaInt)
                canvas.drawCircle(cx, topY - width * 0.16f + hover, width * 0.09f, fillPaint)
            }
            AccessoryType.HALO -> {
                strokePaint.color = withAlpha(gold, alphaInt)
                strokePaint.strokeWidth = max(3f, width * 0.12f)
                canvas.drawOval(RectF(cx - width * 0.58f, topY - width * 0.32f + hover, cx + width * 0.58f, topY - width * 0.05f + hover), strokePaint)
            }
            AccessoryType.CAP -> {
                fillPaint.color = withAlpha(primary, alphaInt)
                canvas.drawArc(RectF(cx - width * 0.65f, topY - width * 0.36f, cx + width * 0.65f, topY + width * 0.32f), 180f, 180f, true, fillPaint)
                canvas.drawRoundRect(RectF(cx + width * 0.05f, topY - width * 0.04f, cx + width * 0.92f, topY + width * 0.08f), 6f, 6f, fillPaint)
            }
            AccessoryType.ANTENNA -> {
                strokePaint.color = withAlpha(Color.parseColor("#A7B2D1"), alphaInt)
                strokePaint.strokeWidth = max(2f, width * 0.09f)
                canvas.drawLine(cx, topY + width * 0.08f, cx, topY - width * 0.42f, strokePaint)
                fillPaint.color = withAlpha(primary, alphaInt)
                canvas.drawCircle(cx, topY - width * 0.45f, width * 0.14f, fillPaint)
            }
            AccessoryType.EARS -> {
                fillPaint.color = withAlpha(Color.parseColor("#F5F7FF"), alphaInt)
                canvas.drawOval(RectF(cx - width * 0.42f, topY - width * 0.62f, cx - width * 0.10f, topY + width * 0.12f), fillPaint)
                canvas.drawOval(RectF(cx + width * 0.10f, topY - width * 0.62f, cx + width * 0.42f, topY + width * 0.12f), fillPaint)
                fillPaint.color = withAlpha(Color.parseColor("#FF4D8D"), (alphaInt * 0.7f).toInt())
                canvas.drawOval(RectF(cx - width * 0.32f, topY - width * 0.48f, cx - width * 0.18f, topY + width * 0.02f), fillPaint)
                canvas.drawOval(RectF(cx + width * 0.18f, topY - width * 0.48f, cx + width * 0.32f, topY + width * 0.02f), fillPaint)
            }
            AccessoryType.NONE -> Unit
        }
    }

    private fun drawVoxelCube3D(
        canvas: Canvas,
        unitSize: Float,
        primary: Int,
        secondary: Int,
        accent: Int,
        accessory: AccessoryType,
        alphaInt: Int
    ) {
        val yaw = simTime * 1.1f + smoothTiltX * 0.9f
        val pitch = 0.35f + smoothTiltY * 0.5f + sin(simTime * 1.5f) * 0.15f
        val r = unitSize * 0.30f

        val vertices = arrayOf(
            Vec3(-r, -r, -r), Vec3(r, -r, -r), Vec3(r, r, -r), Vec3(-r, r, -r),
            Vec3(-r, -r, r), Vec3(r, -r, r), Vec3(r, r, r), Vec3(-r, r, r)
        ).map { rotate3D(it, yaw, pitch) }

        val faces = listOf(
            intArrayOf(0, 1, 2, 3) to primary,
            intArrayOf(4, 5, 6, 7) to secondary,
            intArrayOf(0, 1, 5, 4) to lightenRaw(primary, 0.25f),
            intArrayOf(2, 3, 7, 6) to darken(primary, 0.65f),
            intArrayOf(1, 2, 6, 5) to accent,
            intArrayOf(0, 3, 7, 4) to darken(secondary, 0.8f)
        ).sortedBy { (idx, _) -> idx.map { vertices[it].z }.average() }

        val fov = unitSize * 2.4f
        val path = Path()
        for ((idx, baseColor) in faces) {
            path.reset()
            idx.forEachIndexed { pos, vIndex ->
                val v = vertices[vIndex]
                val scale = fov / (fov + v.z + unitSize * 0.6f)
                val sx = v.x * scale
                val sy = v.y * scale
                if (pos == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
            }
            path.close()
            fillPaint.color = withAlpha(baseColor, alphaInt)
            canvas.drawPath(path, fillPaint)
            strokePaint.color = Color.argb((alphaInt * 0.35f).toInt(), 255, 255, 255)
            strokePaint.strokeWidth = 2f
            canvas.drawPath(path, strokePaint)
        }

        val eyeY = -unitSize * 0.04f
        fillPaint.color = withAlpha(Color.WHITE, alphaInt)
        canvas.drawCircle(-unitSize * 0.09f, eyeY, unitSize * 0.06f, fillPaint)
        canvas.drawCircle(unitSize * 0.09f, eyeY, unitSize * 0.06f, fillPaint)
        fillPaint.color = withAlpha(Color.parseColor("#101426"), alphaInt)
        canvas.drawCircle(-unitSize * 0.08f, eyeY, unitSize * 0.03f, fillPaint)
        canvas.drawCircle(unitSize * 0.10f, eyeY, unitSize * 0.03f, fillPaint)

        drawAccessory(canvas, accessory, 0f, -r * 1.15f, unitSize * 0.42f, primary, Color.parseColor("#FFC94A"), alphaInt)
    }

    private fun drawSoccerBall3D(canvas: Canvas, cx: Float, cy: Float, radius: Float, accentGlow: Int, spin: Float, alphaInt: Int) {
        fillPaint.shader = RadialGradient(
            cx - radius * 0.3f, cy - radius * 0.3f, radius * 1.35f,
            withAlpha(Color.WHITE, alphaInt),
            withAlpha(Color.parseColor("#BCC6DC"), alphaInt),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, radius, fillPaint)
        fillPaint.shader = null

        val patchCenters = arrayOf(
            Vec3(0f, 0f, 1f), Vec3(0.85f, 0.3f, 0.4f), Vec3(-0.85f, -0.3f, 0.4f),
            Vec3(0f, 0.85f, 0.45f), Vec3(0f, -0.85f, 0.45f), Vec3(0f, 0f, -1f)
        )
        fillPaint.color = withAlpha(Color.parseColor("#14192E"), alphaInt)
        for (center in patchCenters) {
            val rotated = rotate3D(center, spin, spin * 0.55f)
            if (rotated.z > 0.05f) {
                val px = cx + rotated.x * radius * 0.72f
                val py = cy + rotated.y * radius * 0.72f
                val pr = radius * 0.30f * (0.5f + rotated.z * 0.5f)
                canvas.drawCircle(px, py, pr, fillPaint)
            }
        }
        strokePaint.color = withAlpha(accentGlow, (alphaInt * 0.7f).toInt())
        strokePaint.strokeWidth = max(1.5f, radius * 0.14f)
        canvas.drawCircle(cx, cy, radius, strokePaint)
    }

    private fun drawOrbitingProp3D(canvas: Canvas, prop: PropType, cx: Float, cy: Float, unitSize: Float, secondary: Int, accent: Int, alphaInt: Int) {
        val orbitAngle = simTime * 2.6f
        val ox = cx + cos(orbitAngle) * unitSize * 0.46f
        val oy = cy + sin(orbitAngle * 2f) * unitSize * 0.10f
        val scale = 0.75f + (sin(orbitAngle) + 1f) * 0.18f
        val r = unitSize * 0.09f * scale
        fillPaint.color = withAlpha(if (prop == PropType.STAR_ORB) accent else secondary, alphaInt)
        canvas.drawCircle(ox, oy, r, fillPaint)
        strokePaint.color = withAlpha(Color.WHITE, (alphaInt * 0.65f).toInt())
        strokePaint.strokeWidth = 2f
        canvas.drawOval(RectF(ox - r * 1.6f, oy - r * 0.55f, ox + r * 1.6f, oy + r * 0.55f), strokePaint)
    }

    private fun rotate3D(v: Vec3, yaw: Float, pitch: Float): Vec3 {
        val cy = cos(yaw); val sy = sin(yaw)
        val x1 = v.x * cy - v.z * sy; val z1 = v.x * sy + v.z * cy
        val cp = cos(pitch); val sp = sin(pitch)
        val y2 = v.y * cp - z1 * sp; val z2 = v.y * sp + z1 * cp
        return Vec3(x1, y2, z2)
    }

    private fun parseHexSafe(hex: String, fallback: Int): Int = runCatching { Color.parseColor(hex) }.getOrDefault(fallback)
    private fun withAlpha(color: Int, alpha: Int): Int = Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    private fun lighten(color: Int, factor: Float, alpha: Int): Int = Color.argb(
        alpha,
        (Color.red(color) + (255 - Color.red(color)) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) + (255 - Color.green(color)) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) + (255 - Color.blue(color)) * factor).toInt().coerceIn(0, 255)
    )
    private fun lightenRaw(color: Int, factor: Float): Int = lighten(color, factor, 255)
    private fun darken(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) * factor).toInt().coerceIn(0, 255)
    )
}
