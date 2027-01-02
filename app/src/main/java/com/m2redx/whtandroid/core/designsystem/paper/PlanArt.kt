package com.m2redx.whtandroid.core.designsystem.paper

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import com.m2redx.whtandroid.domain.plan.PlanPicture

/** One piece of cut paper. Drawn around 0,0 and about 140 wide. */
private class Piece(data: String, val color: Color, strokeWidth: Float? = null) {
    val path: Path = PathParser().parsePathString(data).toPath()
    val style = strokeWidth?.let { Stroke(it, cap = StrokeCap.Round, join = StrokeJoin.Round) }
}

/** Decoration only: the title next to it says what it is. */
@Composable
fun PlanArt(picture: PlanPicture, size: Dp, modifier: Modifier = Modifier) {
    val pieces = remember(picture) { piecesOf(picture) }
    Canvas(modifier = modifier.size(size)) {
        val scale = this.size.minDimension / ART_SIZE
        withTransform({
            translate(center.x, center.y)
            scale(scale, scale, pivot = Offset.Zero)
            if (picture == PlanPicture.DUMBBELL) rotate(-22f, pivot = Offset.Zero)
        }) {
            pieces.forEach { piece ->
                if (piece.style == null) drawPath(piece.path, piece.color) else drawPath(piece.path, piece.color, style = piece.style)
            }
        }
    }
}

private const val ART_SIZE = 150f

private fun circle(x: Int, y: Int, r: Int) = "M${x - r} ${y}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0z"

private fun bar(x: Int, y: Int, width: Int, height: Int, r: Int = minOf(width, height) / 2) =
    "M${x + r} ${y}h${width - 2 * r}a$r $r 0 0 1 $r ${r}v${height - 2 * r}a$r $r 0 0 1 ${-r} ${r}h${2 * r - width}" +
        "a$r $r 0 0 1 ${-r} ${-r}v${2 * r - height}a$r $r 0 0 1 $r ${-r}z"

private fun piecesOf(picture: PlanPicture): List<Piece> = when (picture) {
    PlanPicture.DUMBBELL -> listOf(
        Piece(bar(-50, -7, 100, 14), PaperWhite),
        Piece(bar(-54, -40, 22, 80) + bar(32, -40, 22, 80), Sunny),
        Piece(bar(-72, -26, 15, 52) + bar(57, -26, 15, 52), Coral),
    )
    PlanPicture.SHOE -> listOf(
        Piece("M-56 24V-20c12 10 24 10 32-5l40 29c10 7 38 7 38 20z", Coral),
        Piece(bar(-58, 24, 114, 15), PaperWhite),
        Piece("M-14-8l-9 10M0 2l-9 10", PaperWhite, 6f),
    )
    PlanPicture.BAG -> listOf(
        Piece("M-20-18v-10a20 20 0 0 1 40 0v10", PaperWhite, 9f),
        Piece("M-42-20H42l8 66H-50z", Blush),
        Piece("M-16 2a16 16 0 0 0 32 0", Ink, 7f),
    )
    PlanPicture.TOOTH -> listOf(
        Piece(
            "M0-34C-15-46-48-44-48-10-48 18-36 26-33 48-30 62-15 60-13 45-10 30-7 22 0 22S10 30 13 45" +
                "C15 60 30 62 33 48 36 26 48 18 48-10 48-44 15-46 0-34Z",
            PaperWhite,
        ),
    )
    PlanPicture.PHONE -> listOf(
        Piece(
            "M-52-40c0-17 23-23 32-9l9 16c5 9-6 17-11 22 6 15 17 26 32 32 5-6 12-16 22-11l16 9c14 9 8 32-9 32" +
                "-50 0-91-41-91-91z",
            Blush,
        ),
    )
    PlanPicture.BOOK -> listOf(
        Piece("M-58-34C-37-46-18-44 0-30V42C-18 28-37 26-58 37Z", PaperWhite),
        Piece("M58-34C37-46 18-44 0-30V42C18 28 37 26 58 37Z", Sunny),
    )
    PlanPicture.CAKE -> listOf(
        Piece("M0-46v20", Sunny, 8f),
        Piece(circle(0, -56, 7), Coral),
        Piece(bar(-48, -26, 96, 72, 15), PaperWhite),
        Piece("M-48-4V-11a15 15 0 0 1 15-15h66a15 15 0 0 1 15 15v7c-12 14-20 14-32 0-12 14-20 14-32 0-12 14-20 14-32 0z", Blush),
    )
    PlanPicture.PILL -> listOf(
        Piece("M-30 52a25 25 0 0 1-22-40l25-34 41 30-25 34a25 25 0 0 1-19 10z", PaperWhite),
        Piece("M-27-22L-2-52a25 25 0 0 1 41 30L14 8z", Coral),
    )
    PlanPicture.DROP -> listOf(
        Piece("M0-60C26-26 42-6 42 16a42 42 0 0 1-84 0C-42-6-26-26 0-60Z", SkyBlue),
        Piece("M-22 18a22 22 0 0 0 18 21", PaperWhite, 7f),
    )
    PlanPicture.CUP -> listOf(
        Piece("M32-14h10a18 18 0 0 1 0 36H30", PaperWhite, 10f),
        Piece("M-46-30H36V10a38 38 0 0 1-38 38h-6a38 38 0 0 1-38-38z", PaperWhite),
        Piece("M-22-42c-8-9 8-13 0-24M8-42c-8-9 8-13 0-24", Coral, 7f),
    )
    PlanPicture.SCREEN -> listOf(
        Piece("M0 26v20M-22 48h44", PaperWhite, 9f),
        Piece(bar(-56, -46, 112, 76, 14), PaperWhite),
        Piece("M-28 10V-6M0 10V-26M28 10V-14", Coral, 11f),
    )
    PlanPicture.CAT -> listOf(
        Piece("M-44 38V-46l25 20h38l25-20V38a16 16 0 0 1-16 16h-56a16 16 0 0 1-16-16z", PaperWhite),
        Piece(circle(-17, 6, 6) + circle(17, 6, 6), Ink),
        Piece("M-9 23q9 8 18 0", Ink, 5f),
    )
    PlanPicture.HEART -> listOf(Piece("M0 48S-56 14-56-16A28 28 0 0 1 0-30 28 28 0 0 1 56-16C56 14 0 48 0 48Z", Coral))
    PlanPicture.PLATE -> listOf(
        Piece(circle(0, 0, 40), PaperWhite),
        Piece(circle(0, 0, 24), Coral),
        Piece("M-60-38v20a8 8 0 0 0 16 0v-20M-52-14v56", Sunny, 7f),
        Piece("M56 42v-82c-12 8-12 34-8 48h8", Sunny, 7f),
    )
    PlanPicture.BOX -> listOf(
        Piece(bar(-50, -18, 100, 66, 8), Coral),
        Piece(bar(-56, -42, 112, 28, 8), Sunny),
        Piece("M0-38V10", PaperWhite, 14f),
    )
    PlanPicture.LEAF -> listOf(
        Piece("M-38 40C-52-24 0-54 52-50 54 0 26 52-38 40Z", Mint),
        Piece("M-48 52L18-18", Ink, 7f),
    )
    PlanPicture.MOON -> listOf(
        Piece("M10-54A54 54 0 1 0 52 20 44 44 0 0 1 10-54Z", Cream),
        Piece(circle(34, -30, 5) + circle(54, -8, 4), Sunny),
    )
    PlanPicture.CALENDAR -> listOf(
        Piece(bar(-48, -42, 96, 92, 16), PaperWhite),
        Piece("M-48-12v-14a16 16 0 0 1 16-16h64a16 16 0 0 1 16 16v14z", Coral),
        Piece("M-22-52v18M22-52v18", Sunny, 9f),
        Piece(circle(0, 18, 14), Violet),
    )
    PlanPicture.CHECK -> listOf(
        Piece(circle(0, 0, 48), Sunny),
        Piece("M-21 1l15 15 28-32", Ink, 11f),
    )
    PlanPicture.REPEAT -> listOf(
        Piece("M-42 8a42 42 0 0 1 72-37M42-8a42 42 0 0 1-72 37", PaperWhite, 12f),
        Piece("M34-52v28H6zM-34 52v-28h28z", Coral),
    )
    PlanPicture.BELL -> listOf(
        Piece(circle(0, 42, 13), Coral),
        Piece("M0-54a38 38 0 0 1 38 38c0 32 6 40 16 52H-54c10-12 16-20 16-52A38 38 0 0 1 0-54Z", Sunny),
    )
}
