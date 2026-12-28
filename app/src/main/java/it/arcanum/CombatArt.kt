package it.arcanum

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.*
import it.arcanum.domain.*
import kotlin.math.*

private val ink = Color(0xFF0B0B16)
private val gilt = Color(0xFFE6AD5D)
private val light = Color(0xFFFFEDB2)
private val frost = Color(0xFF89BEFF)
private val violet = Color(0xFFBD86FF)
private val verdigris = Color(0xFF5BF5E2)
private val ember = Color(0xFFFF7043)

private fun DrawScope.polygon(fill: Color, vararg xy: Float) {
    val path = Path()
    path.moveTo(xy[0], xy[1])
    for (i in 2 until xy.size step 2) path.lineTo(xy[i], xy[i + 1])
    path.close()
    drawPath(path, fill)
}

private fun DrawScope.stroke(c: Color, w: Float, x: Float, y: Float, x2: Float, y2: Float) =
    drawLine(c, Offset(x, y), Offset(x2, y2), w, StrokeCap.Round)

private fun DrawScope.aura(c: Color, radius: Float, at: Offset) {
    drawCircle(Brush.radialGradient(listOf(c, c.copy(alpha = 0f)), at, radius), radius, at)
}

private fun DrawScope.star(c: Color, x: Float, y: Float, r: Float) {
    polygon(c, x,y-r*1.35f, x+r*.23f,y-r*.22f, x+r,y, x+r*.22f,y+r*.22f,
        x,y+r*1.35f, x-r*.22f,y+r*.22f, x-r,y, x-r*.22f,y-r*.22f)
}

private fun DrawScope.seal(c: Color, radius: Float, angle: Float) {
    drawCircle(c.copy(alpha = .14f), radius, Offset.Zero)
    drawCircle(c, radius, Offset.Zero, style = Stroke(2.4f))
    drawCircle(c.copy(alpha = .82f), radius * .78f, Offset.Zero, style = Stroke(1.3f))
    rotate(angle, Offset.Zero) {
        for (i in 0..5) rotate(i * 60f, Offset.Zero) {
            stroke(c, 1.5f, 0f,-radius*.78f, radius*.676f, radius*.39f)
            if (i % 2 == 0) star(light, 0f, -radius, 5f)
        }
    }
}

private fun DrawScope.shadow(width: Float) {
    scale(1f, .29f, Offset.Zero) {
        aura(ink.copy(alpha = .94f), width * 1.5f, Offset.Zero)
        aura(ink.copy(alpha = .95f), width, Offset(0f, -4f))
    }
}

/** Absolute bounds and pivots from duel.webp (1086 × 1448, drawable-nodpi).
 * The two long weapons occupy space above the following figure's cloak. */
private class Pose(
    left: Int, top: Int, right: Int, bottom: Int,
    val pivotX: Int, val pivotY: Int, vararg contour: Int
) {
    val offset = IntOffset(left, top)
    val size = IntSize(right - left, bottom - top)
    val mask = if (contour.isEmpty()) null else Path().apply {
        moveTo(contour[0].toFloat(), contour[1].toFloat())
        for (i in 2 until contour.size step 2) lineTo(contour[i].toFloat(), contour[i+1].toFloat())
        close()
    }
}

private enum class Actor(val scale: Float, vararg val poses: Pose) {
    MAGE(.47f,
        Pose(2, 0, 320, 357, 160, 347,
            2,0, 320,0, 320,341, 260,341, 252,357, 2,357),
        Pose(320, 0, 825, 359, 530, 345,
            320,0, 825,0, 825,180, 719,286, 719,359, 320,359),
        Pose(719, 0, 1086, 370, 910, 344,
            825,0, 1086,0, 1086,370, 719,370, 719,286, 825,180)
    ),
    GUARDIAN(.51f,
        Pose(0, 346, 330, 766, 145, 743,
            0,358, 252,358, 262,346, 330,346, 330,530, 269,550, 269,766, 0,766),
        Pose(269, 382, 857, 766, 531, 740,
            330,382, 857,382, 857,493, 804,565, 760,640, 724,713,
            724,766, 269,766, 269,550, 330,530),
        Pose(724, 370, 1086, 766, 930, 738,
            857,370, 1086,370, 1086,766, 724,766, 724,713, 760,640, 804,565, 857,493)
    ),
    SCRAPER(.46f,
        Pose(0, 769, 343, 1037, 141, 1012),
        Pose(343, 770, 807, 1037, 520, 994),
        Pose(807, 770, 1086, 1037, 920, 1000)
    ),
    NOX(.25f,
        Pose(0, 1038, 291, 1448, 173, 1300),
        Pose(291, 1038, 733, 1448, 522, 1285),
        Pose(733, 1038, 1086, 1448, 903, 1236)
    )
}

private val crimson = ColorFilter.tint(Color(0x66A22048), BlendMode.SrcAtop)
private val indigo = ColorFilter.tint(Color(0x6654379D), BlendMode.SrcAtop)
private val honey = ColorFilter.tint(gilt.copy(alpha = .41f), BlendMode.SrcAtop)
private val amethyst = ColorFilter.tint(violet.copy(alpha = .43f), BlendMode.SrcAtop)
private val warmFlash = ColorFilter.tint(light.copy(alpha = .52f), BlendMode.SrcAtop)
private val damageFlash = ColorFilter.tint(ember.copy(alpha = .35f), BlendMode.SrcAtop)

/** Draw one cel at its original proportions. Only the guardian's two adjacent
 * poses share the same diagonal cutting line, so the blade remains intact. */
private fun DrawScope.pose(
    atlas: ImageBitmap, actor: Actor, frame: Int, tint: ColorFilter? = null, dy: Float = 0f
) {
    val cell = actor.poses[frame]
    withTransform({
        translate(-cell.pivotX * actor.scale, dy - cell.pivotY * actor.scale)
        scale(actor.scale, actor.scale, Offset.Zero)
    }) {
        fun paint() = drawImage(
            image = atlas, srcOffset = cell.offset, srcSize = cell.size,
            dstOffset = cell.offset, dstSize = cell.size,
            colorFilter = tint, filterQuality = FilterQuality.Medium
        )
        if (cell.mask == null) paint() else clipPath(cell.mask) { paint() }
    }
}

/** A continuous plume, derived entirely from simulation time so it freezes on pause. */
private fun DrawScope.sparks(t: Float, color: Color, radius: Float, height: Float, count: Int) {
    for (i in 0 until count) {
        val life = (i * .618f + t * .013f) % 1f
        val angle = i * 2.4f + life * .75f
        val at = Offset(cos(angle) * radius * (1f - .35f * life), sin(angle) * radius * .27f - life * height)
        val glow = sin(life * PI.toFloat()).coerceIn(0f, 1f)
        drawLine(color.copy(alpha = glow * .85f), at, at + Offset(-cos(angle), 2f + i % 4),
            if (i % 3 == 0) 2.4f else 1.4f, StrokeCap.Round)
    }
}

private fun DrawScope.wizard(atlas: ImageBitmap, b: Battle, cloak: Int, t: Float, reduced: Boolean) {
    val casting = b.cooldown > 12
    val frame = when {
        b.guard > 0 || b.hurt > 9 -> 2
        casting || b.dash > 0 -> 1
        else -> 0
    }
    val tint = when {
        b.hurt > 16 && !reduced -> damageFlash
        cloak == 1 -> crimson
        cloak == 2 -> indigo
        else -> null
    }
    val lift = if (b.walking) -abs(sin(t * .22f)) * 5f else 0f
    shadow(50f)
    scale(1f, .27f, Offset.Zero) {
        drawCircle(verdigris.copy(.67f), 48f, Offset.Zero, style = Stroke(2.4f))
        aura(verdigris.copy(.24f), 64f, Offset.Zero)
    }
    if (casting) {
        val magic = b.bolts.any { it.magic } || b.cooldown > 25
        val glow = when {
            !magic -> verdigris
            b.spell?.element == Element.FIRE -> ember
            else -> frost
        }
        aura(glow.copy(.68f), 52f, Offset(54f, -93f))
        if (!reduced) translate(49f, -61f) { sparks(t, glow, 32f, 79f, 14) }
    }
    pose(atlas, Actor.MAGE, frame, tint, dy = lift)
    if (b.guard > 0 || b.protectedByNox) {
        val c = if (b.protectedByNox) light else verdigris
        translate(0f, -73f) {
            drawCircle(Brush.radialGradient(listOf(Color.Transparent, c.copy(.03f), c.copy(.31f)),
                Offset.Zero, 85f), 85f, Offset.Zero)
            drawCircle(c.copy(.84f), 86f, Offset.Zero, style = Stroke(1.7f))
            rotate(t * 2f, Offset.Zero) {
                for (i in 0..5) drawArc(c, i * 60f, 28f, false, Offset(-81f, -81f),
                    Size(162f,162f), style = Stroke(2.6f))
            }
        }
        if (!reduced) sparks(t, c, 75f, 152f, 28)
    }
}

private fun DrawScope.owl(atlas: ImageBitmap, b: Battle, plumage: Int, t: Float, reduced: Boolean) {
    val tint = when (plumage) { 1 -> honey; 2 -> amethyst; else -> null }
    val frame = when ((t.toInt() / 7) % 4) { 0 -> 0; 2 -> 2; else -> 1 }
    val glow = when {
        b.noxHp <= 25 -> ember
        b.protectedByNox -> light
        else -> verdigris
    }
    aura(glow.copy(.56f), 50f, Offset.Zero)
    if (!reduced) translate(0f, 21f) { sparks(t, glow, 37f, 54f, 10) }
    pose(atlas, Actor.NOX, frame, tint)
    if (b.noxHp <= 25) {
        stroke(ink, 5f, -17f, 28f, 17f, 28f)
        stroke(ember, 3f, -17f, 28f, -17f + 34f * b.noxHp.toFloat() / b.noxMax, 28f)
    }
}

private fun DrawScope.opponent(atlas: ImageBitmap, b: Battle, t: Float, reduced: Boolean) {
    val broken = b.stage == Stage.FRACTURE
    val charging = b.stage == Stage.WARNING
    val striking = b.stage == Stage.RECOVERY && b.remaining > if (b.boss) 52 else 71
    val frame = when {
        broken || b.flash > 4 -> 2
        charging && b.remaining < 32 || striking -> 1
        else -> 0
    }
    val color = when {
        broken -> light
        b.phase == 1 -> ember
        b.phase == 2 -> frost
        else -> violet
    }
    val centerY = if (b.boss) -98f else -56f
    val radius = if (b.boss) 87f else 58f
    val charge = if (charging) 1 - b.remaining / b.hazard.ticks.toFloat() else 0f
    shadow(radius)
    if (broken || b.boss && b.exposed && !b.immune) {
        scale(1f, .35f, Offset.Zero) { seal(light, 92f, t) }
    }
    if (charging || broken || b.stage == Stage.CHANGE) {
        aura(color.copy(.42f + .30f * charge), radius * 1.75f, Offset(0f, centerY))
        if (!reduced) sparks(t, color, radius, -2f * centerY, 29)
    }
    val lift = if (b.stage == Stage.ADVANCE) -abs(sin(t * .15f)) * 4f else 0f
    val lightHit = if (b.flash > 7 && !reduced) warmFlash else null
    pose(atlas, if (b.boss) Actor.GUARDIAN else Actor.SCRAPER, frame, lightHit, dy = lift)
    if (b.locked) {
        val y = if (b.boss) -204f else -122f
        star(gilt, 0f, y, 7f)
        drawArc(light, 36f, 108f, false, Offset(-15f,y-13f), Size(30f,26f), style = Stroke(2.5f))
    }
    if (b.flash > 0) {
        aura(light.copy(alpha = b.flash * .055f), 54f, Offset(0f, centerY))
        if (!reduced) for (i in 0..15) {
            val r = (12 - b.flash) * (3f + i % 4)
            val direction = Offset(cos(i * 2.4f), sin(i * 2.4f))
            val point = direction * r + Offset(0f, centerY)
            drawLine(light.copy(alpha = b.flash / 12f), point, point + direction * (8f + i % 5), 2.5f)
        }
    }
}

private fun DrawScope.telegraph(b: Battle, t: Float) {
    val k = 1f - b.remaining.toFloat() / b.hazard.ticks
    val tone = if (b.threat) ember else gilt
    val fill = tone.copy(alpha = .12f + k*.27f)
    val loc = Offset(b.enemy.x, b.enemy.y)
    when (b.hazard) {
        Hazard.LUNGE -> translate(loc.x,loc.y) {
            rotate(atan2(b.line.y,b.line.x)*180f/PI.toFloat(),Offset.Zero) {
                val r = Combat.LANE
                drawRect(fill,Offset(0f,-r),Size(900f,2*r))
                for (sign in listOf(-1f,1f)) {
                    stroke(light,2.5f,0f,r*sign,900f,r*sign)
                    stroke(tone,4f,0f,r*sign*(1-k),900f,r*sign*(1-k))
                    for (i in 1..8) {
                        val x = i*100f
                        stroke(light.copy(.87f),4f,x-20,sign*17f,x,0f)
                    }
                }
            }
        }
        Hazard.SWEEP -> {
            val angle = if (loc.x < 360f) 60f else 240f
            val radius = Combat.ARC
            val path = Path().apply {
                moveTo(loc.x,loc.y)
                arcTo(Rect(loc,radius), angle, 240f, false)
                close()
            }
            drawPath(path, fill)
            drawPath(path, light, style=Stroke(3f))
            drawArc(tone,angle,240f,false, loc-Offset(radius*k,radius*k),
                Size(radius*2*k,radius*2*k),style = Stroke(6f))
            val d = if (loc.x < 360f) 1 else -1
            val x = loc.x + d*143f
            stroke(verdigris,5f,x-12,-18f+loc.y,x-12,loc.y+20f)
            stroke(verdigris,5f,x+12,-18f+loc.y,x+12,loc.y+20f)
            stroke(verdigris,5f,x-12,-18f+loc.y,x+12,loc.y-18f)
        }
        Hazard.RITUAL -> {
            translate(b.target.x,b.target.y) {
                drawCircle(fill,Combat.DISK,Offset.Zero)
                drawCircle(light,Combat.DISK,Offset.Zero,style = Stroke(3f))
                seal(tone,Combat.DISK*(1-k),t*.9f)
            }
            translate(loc.x,loc.y) { seal(light,47f,t*.7f) }
        }
    }
}

internal fun DrawScope.drawBattle(atlas: ImageBitmap, b: Battle, a: Adventure, reduced: Boolean) {
    val xScale = size.width / 720f
    val yScale = size.height * .68f / 520f
    val offsetY = size.height * .27f
    val t = if (reduced) 0f else b.tick.toFloat()
    fun pos(p: Point2) = Offset(p.x * xScale, p.y * yScale + offsetY)
    val unit = min(xScale, size.height / 665f)
    clipRect {
        if (b.stage == Stage.WARNING) clipRect(top = size.height * .195f) {
            withTransform({
                translate(0f, offsetY)
                scale(xScale, yScale, Offset.Zero)
            }) { telegraph(b, t) }
        }

        fun actor(p: Point2, facesRight: Boolean, block: DrawScope.() -> Unit) {
            val at = pos(p)
            val s = unit * (.94f + p.y * .00035f)
            withTransform({
                translate(at.x, at.y)
                scale(if (facesRight) s else -s, s, Offset.Zero)
            }, block)
        }
        fun player() {
            val facesRight = if (b.locked) b.enemy.x > b.player.x else b.aim.x >= 0f
            if (b.dash > 0 && !reduced) {
                val point = pos(b.player)
                for (i in 0..14) {
                    val behind = pos(b.player - b.dashVector * (32f + i * 6f))
                    val shift = Offset(i % 3 * unit * 7f, -unit * (i * 6f + 24f))
                    if (behind != point) drawLine(
                        Brush.linearGradient(listOf(Color.Transparent, verdigris.copy(.63f)), behind, point),
                        behind + shift, point + shift, unit * (1f + i % 4), StrokeCap.Round
                    )
                }
            }
            actor(b.player, facesRight) {
                wizard(atlas, b, a.cloak, t, reduced)
                if (b.hasNox) {
                    val side = if (facesRight && b.player.x < 120f || !facesRight && b.player.x > 600f) 1 else -1
                    translate(side * 76f, -140f + sin(t * .12f) * 7f) {
                        owl(atlas, b, a.plumage, t, reduced)
                    }
                }
            }
        }
        fun enemy() {
            if (b.stage == Stage.REST) {
                val time = if (reduced) 1f else min(1f, (135 - b.remaining) / 75f)
                val center = Point2(360f, 230f)
                val point = b.enemy + (center - b.enemy) * (1f - (1f - time).pow(2))
                actor(point, true) {
                    val y = -24f - 54f * sin(time * PI.toFloat())
                    aura(gilt.copy(.87f), 53f, Offset(0f,y))
                    translate(0f, y) {
                        seal(gilt, 27f, t)
                        star(light, 0f, 0f, 13f)
                        if (!reduced) sparks(t, light, 28f, 76f, 16)
                    }
                }
                return
            }
            actor(b.enemy, b.enemy.x < b.player.x) { opponent(atlas, b, t, reduced) }
        }
        if (b.enemy.y > b.player.y) { player(); enemy() } else { enemy(); player() }
        for (bolt in b.bolts) {
            val color = when {
                !bolt.magic -> verdigris
                b.spell?.element == Element.FIRE -> ember
                else -> frost
            }
            val r = if (!bolt.magic) 8f else if (b.spell?.form == Form.SPHERE) 23f else 14f
            val up = Offset(0f, unit * 82f)
            val point = pos(bolt.pos) - up
            val end = pos(bolt.pos - bolt.velocity * 3f) - up
            if (point != end) drawLine(Brush.linearGradient(listOf(color.copy(alpha = 0f), color), end, point),
                end, point, unit * r, StrokeCap.Round)
            if (!reduced) {
                for (i in 1..13) {
                    val along = (i * .56f + t * .1f) % 1f
                    val side = Offset(cos(i * 2.4f), sin(i * 2.4f)) * (along * unit * r * 2.2f)
                    val at = point + (end - point) * (along * 1.7f) + side
                    drawCircle(color.copy(alpha = 1f - along), unit * 2.6f, at)
                }
            }
            aura(color.copy(.89f), unit * r * 2.7f, point)
            drawCircle(color, r * unit, point)
            drawCircle(light, .64f * r * unit, point)
        }
        if (!reduced && b.hurt > 0) {
            val c = ember.copy(alpha = b.hurt * .012f)
            drawRect(Brush.horizontalGradient(listOf(c, Color.Transparent, Color.Transparent, c)))
        }
    }
}




/** Costume check with the same silhouettes and dyes used during a duel. */
internal fun DrawScope.costume(atlas: ImageBitmap, cloak: Int, plumage: Int, owl: Boolean) {
    val zoom = min(size.width / 300f, size.height / 193f)
    translate(size.width / 2f, size.height * .93f) {
        scale(zoom, zoom, Offset.Zero) {
            translate(if (owl) -47f else 0f, 0f) {
                shadow(62f)
                aura(gilt.copy(.34f), 111f, Offset(0f,-77f))
                pose(atlas, Actor.MAGE, 0, when (cloak) { 1 -> crimson; 2 -> indigo; else -> null })
            }
            if (owl) translate(68f, -106f) {
                aura(verdigris.copy(.38f), 67f, Offset.Zero)
                pose(atlas, Actor.NOX, 1, when (plumage) { 1 -> honey; 2 -> amethyst; else -> null })
            }
        }
    }
}
