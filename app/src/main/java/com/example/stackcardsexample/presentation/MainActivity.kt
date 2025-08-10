package com.example.stackcardsexample.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.stackcardsexample.presentation.stack.CoordinatorView
import com.example.stackcardsexample.presentation.stack.StackColumn
import com.example.stackcardsexample.presentation.stack.model.ScrollCoordinator
import com.example.stackcardsexample.presentation.stack.model.StackingProperties
import com.example.stackcardsexample.presentation.stack.model.StackingState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val lazyListState = rememberLazyListState()
                CoordinatorView(
                    lazyListState = lazyListState,
                    modifier = Modifier.fillMaxSize()
                ) { scrollCoordinator, customModifier ->
                    LazyColumn(
                        modifier = customModifier
                            .fillMaxSize()
                            .animateContentSize()
                            .padding(16.dp),
                        state = lazyListState,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        val boxModifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .height(200.dp)

                        item {
                            Box(
                                modifier = boxModifier.background(Color.Red)
                            )
                        }

                        item {
                            Box(
                                modifier = boxModifier.background(Color.Yellow)
                            )
                        }


                        item {
                            Box(
                                modifier = boxModifier.background(Color.Blue)
                            )
                        }

                        item {
                            MetalGearSolidSection(
                                sectionIndex = 3,
                                scrollCoordinator = scrollCoordinator,
                            )
                        }

                        item {
                            Box(
                                modifier = boxModifier.background(Color.Blue)
                            )
                        }

                        item {
                            Box(
                                modifier = boxModifier.background(Color.Yellow)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MetalGearSolidSection(
    sectionIndex: Int,
    scrollCoordinator: ScrollCoordinator,
    modifier: Modifier = Modifier,
) {
    val images = listOf(
        "https://static0.gamerantimages.com/wordpress/wp-content/uploads/2024/01/metal-gear-solid-1-snake-screenshot.jpg",
        "https://platform.polygon.com/wp-content/uploads/sites/2/chorus/uploads/chorus_asset/file/22343299/raiden.png",
        "https://static1.thegamerimages.com/wordpress/wp-content/uploads/2019/12/Unarmed-Man.png",
        "https://culturageek.com.ar/wp-content/uploads/2024/08/Metal-Gear-Solid-4.webp",
        "https://cdn.mos.cms.futurecdn.net/3c8887f95e79f55922559a62dbc3cbf8-1200-80.png",
        "https://www.sideshow.com/cdn-cgi/image/quality=90,f=auto/https://www.sideshow.com/storage/product-images/903970/cyborg-ninja_metal-gear-solid_gallery_5c4bc93c1a969.jpg"
    )
    val stackingProperties = StackingProperties(
        itemContainerHeight = 294.dp,
        itemOffset = 20.dp
    )

    val density = LocalDensity.current
    val itemHeight = with(density) { stackingProperties.itemContainerHeight.toPx() }
    val itemOffset = with(density) { stackingProperties.itemOffset.toPx() }
    val stackingState = remember {
        StackingState(
            sourceList = images.toMutableList(),
            properties = stackingProperties,
            itemContainerPx = itemHeight,
            stackingOffsetPx = itemOffset
        )
    }

    StackColumn(
        stackingState = stackingState,
        lazyItemIndex = sectionIndex,
        scrollCoordinator = scrollCoordinator,
        modifier = modifier
    ) { itemContent ->
        val imageUrl = itemContent.item
        Image(
            painter = rememberAsyncImagePainter(imageUrl),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth(itemContent.sizeFraction)
                .fillMaxHeight()
                .clip(RoundedCornerShape(20.dp))

        )
    }
}













