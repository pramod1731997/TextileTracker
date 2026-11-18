package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * MILL ATLAS shared component compatibility layer.
 * Existing complex transaction forms retain their behavior but now use the
 * flat, high-contrast, squared industrial visual vocabulary.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtelierTopBar(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        modifier=modifier,
        title={
            Row(verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(11.dp)){
                Box(modifier=Modifier.background(MaterialTheme.colorScheme.onSurface)
                    .padding(horizontal=8.dp,vertical=7.dp)){
                    Text("M / A",fontFamily=MonoFontFamily,fontSize=10.sp,
                        fontWeight=FontWeight.Black,color=MaterialTheme.colorScheme.surface)
                }
                Column(verticalArrangement=Arrangement.spacedBy(3.dp)){
                    Text(eyebrow.uppercase(),fontFamily=MonoFontFamily,
                        fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.sp,
                        color=MaterialTheme.colorScheme.secondary,maxLines=1,
                        overflow=TextOverflow.Ellipsis)
                    Text(title,fontFamily=DisplayFontFamily,
                        fontSize=20.sp,fontWeight=FontWeight.Bold,
                        color=MaterialTheme.colorScheme.onBackground,maxLines=1,
                        overflow=TextOverflow.Ellipsis)
                }
            }
        },
        actions=actions,
        colors=TopAppBarDefaults.topAppBarColors(
            containerColor=MaterialTheme.colorScheme.surface
        )
    )
}

@Composable
fun AtelierCard(
    modifier: Modifier=Modifier,
    containerColor: Color=MaterialTheme.colorScheme.surface,
    borderColor: Color=MaterialTheme.colorScheme.outlineVariant,
    cornerRadius: Dp=4.dp,
    elevation: Dp=0.dp,
    contentPadding: PaddingValues=PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier=modifier,
        shape=RoundedCornerShape(cornerRadius.coerceAtMost(6.dp)),
        colors=CardDefaults.cardColors(
            containerColor=containerColor,
            contentColor=MaterialTheme.colorScheme.onSurface
        ),
        border=BorderStroke(1.dp,borderColor),
        elevation=CardDefaults.cardElevation(defaultElevation=0.dp)
    ){
        Column(modifier=Modifier.padding(contentPadding),content=content)
    }
}

@Composable
fun AtelierEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier=Modifier,
    icon: ImageVector?=null
) {
    Surface(
        modifier=modifier.fillMaxWidth(),
        shape=RoundedCornerShape(4.dp),
        color=MaterialTheme.colorScheme.surface,
        border=BorderStroke(1.dp,MaterialTheme.colorScheme.outline)
    ){
        Column(
            modifier=Modifier.fillMaxWidth().padding(26.dp),
            horizontalAlignment=Alignment.Start,
            verticalArrangement=Arrangement.spacedBy(12.dp)
        ){
            Box(modifier=Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal=10.dp,vertical=8.dp)){
                if(icon!=null){
                    Icon(icon,contentDescription=null,
                        tint=MaterialTheme.colorScheme.primary,
                        modifier=Modifier.size(28.dp))
                }else{
                    Text("00 /",fontFamily=MonoFontFamily,
                        fontSize=17.sp,fontWeight=FontWeight.Bold,
                        color=MaterialTheme.colorScheme.primary)
                }
            }
            Text(title,fontFamily=DisplayFontFamily,
                fontWeight=FontWeight.Bold,fontSize=20.sp,
                color=MaterialTheme.colorScheme.onSurface)
            Text(subtitle,style=MaterialTheme.typography.bodyMedium,
                color=MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
            Text("MILL ATLAS / EMPTY STATE",fontFamily=MonoFontFamily,
                fontSize=9.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun AtelierTagPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier=Modifier
) {
    Surface(modifier=modifier,shape=RoundedCornerShape(2.dp),
        color=containerColor,contentColor=contentColor){
        Text(text.uppercase(),fontFamily=MonoFontFamily,
            fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=0.4.sp,
            modifier=Modifier.padding(horizontal=9.dp,vertical=5.dp),
            maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
