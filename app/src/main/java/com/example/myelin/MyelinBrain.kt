package com.example.myelin

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

//how fast a signal goes at each level in metres a second
//real neurons with no myelin send signals about 1 m/s and fully myelinated ones up to about 100 m/s
val signalSpeeds = listOf(1, 5, 15, 30, 50, 75, 100)

//the signature feature a neuron that grows myelin as you study
//each level wraps one more piece of myelin round the axon and the signal travels faster
//tap it to preview what every level looks like
@Composable
fun MyelinBrainCard(totalSeconds: Int) {
    //0 means show your real level 1 to 7 means show a preview of that level
    var previewLevel by remember { mutableStateOf(0) }

    //works out which level to draw and how full the next piece of myelin is
    val level: Level
    var progress = 0f
    if (previewLevel == 0) {
        level = getLevel(totalSeconds)
        val nextLevel = getNextLevel(level)
        if (nextLevel != level) {
            val start = level.hoursNeeded * 3600
            val end = nextLevel.hoursNeeded * 3600
            progress = (totalSeconds - start).toFloat() / (end - start)
        }
    } else {
        level = levelList[previewLevel - 1]
    }

    val sheathCount = levelList.size //7 pieces of myelin one for each level
    val wrapped = level.number //how many pieces are fully grown
    val speed = signalSpeeds[level.number - 1]

    //the next piece of myelin grows smoothly instead of jumping
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 1000),
        label = "growing"
    )

    //runs forever while the card is on screen
    val infiniteTransition = rememberInfiniteTransition(label = "brain")

    //the signal goes from 0 at the cell body to 1 at the end
    val signal = remember { Animatable(0f) }

    //a coroutine that moves the signal down the axon over and over
    //it restarts every time the level changes so the new speed is used straight away
    LaunchedEffect(level.number) {
        val travelTime = 4500 - level.number * 500 //4 seconds at level 1 down to 1 second at level 7
        while (true) {
            signal.snapTo(0f) //back to the cell body
            signal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = travelTime, easing = LinearEasing)
            )
        }
    }

    //the glow round the cell body gets bigger and smaller like its breathing
    val glow by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse

        ),
        label = "glow"
    )

    //colours come from the theme so it looks right in dark and light mode
    val purple = MaterialTheme.colorScheme.primary
    val teal = MaterialTheme.colorScheme.secondary
    val gold = Color(0xFFFFC107)
    val faded = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable {
                //each tap shows the next level and after genius it goes back to your real one
                previewLevel = if (previewLevel == sheathCount) 0 else previewLevel + 1
            }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "Your Myelin", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Studying wraps your neuron in myelin and myelin makes signals travel faster",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(8.dp))

            //canvas lets us draw shapes ourselves
            Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
                val width = size.width
                val height = size.height
                val middleY = height / 2
                val cellBody = Offset(width * 0.12f, middleY)
                val axonStart = width * 0.12f + 26.dp.toPx() //just after the cell body
                val axonEnd = width * 0.88f

                //the dendrites the branches that take signals in
                val dendriteEnds = listOf(
                    Offset(width * 0.02f, height * 0.12f),
                    Offset(0f, height * 0.5f),
                    Offset(width * 0.03f, height * 0.9f),
                    Offset(width * 0.17f, height * 0.02f),
                    Offset(width * 0.18f, height * 0.98f)
                )
                for (end in dendriteEnds) {
                    drawLine(color = purple, start = cellBody, end = end, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                }

                //the axon the long thin part the signal travels down
                drawLine(
                    color = teal,
                    start = cellBody,
                    end = Offset(axonEnd, middleY),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                //the axon terminals where the signal gets passed on
                val terminalYs = listOf(-22f, 0f, 22f)
                for (y in terminalYs) {
                    val end = Offset(width * 0.97f, middleY + y.dp.toPx())
                    drawLine(color = teal, start = Offset(axonEnd, middleY), end = end, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(color = gold, radius = 5.dp.toPx(), center = end)
                }

                //the 7 pieces of myelin with a little gap between each one like the real nodes of ranvier
                val space = (axonEnd - axonStart) / sheathCount
                val thickness = 14.dp.toPx()
                for (i in 0 until sheathCount) {
                    //the round ends stick out by half the thickness so move them in a bit
                    val start = Offset(axonStart + i * space + thickness / 2 + 2.dp.toPx(), middleY)
                    val end = Offset(axonStart + (i + 1) * space - thickness / 2 - 2.dp.toPx(), middleY)
                    if (i < wrapped) {
                        //fully grown
                        drawLine(color = teal, start = start, end = end, strokeWidth = thickness, cap = StrokeCap.Round)
                    } else {
                        //not grown yet so its faded
                        drawLine(color = faded, start = start, end = end, strokeWidth = thickness, cap = StrokeCap.Round)
                        //the next piece fills up as you get closer to the next level
                        if (i == wrapped && animatedProgress > 0.02f) {
                            val growingEnd = Offset(start.x + (end.x - start.x) * animatedProgress, middleY)
                            drawLine(color = teal.copy(alpha = 0.6f), start = start, end = growingEnd, strokeWidth = thickness, cap = StrokeCap.Round)
                        }
                    }
                }

                //the cell body with a gold glow and a gold nucleus
                drawCircle(color = gold.copy(alpha = 0.25f), radius = 30.dp.toPx() * glow, center = cellBody)
                drawCircle(color = purple, radius = 22.dp.toPx(), center = cellBody)

                drawCircle(color = gold, radius = 8.dp.toPx(), center = cellBody)

                //the signal a glowing dot travelling down the axon
                val signalX = cellBody.x + (axonEnd - cellBody.x) * signal.value
                drawCircle(color = gold.copy(alpha = 0.4f), radius = 12.dp.toPx(), center = Offset(signalX, middleY))
                drawCircle(color = Color.White, radius = 5.dp.toPx(), center = Offset(signalX, middleY))
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "$wrapped of $sheathCount myelin", style = MaterialTheme.typography.titleMedium)
                Text(text = "Signal: $speed m/s", style = MaterialTheme.typography.titleMedium, color = teal)
            }
            //tells you if you are looking at a preview or your real level
            Text(
                text = if (previewLevel == 0) "Level ${level.number}: ${level.name}  (tap to preview other levels)"
                else "Preview of level ${level.number}: ${level.name}  (tap again)",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}