package com.myride.vehicletracker.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.myride.vehicletracker.R
import com.myride.vehicletracker.data.local.VehicleEntity
import com.myride.vehicletracker.data.local.VehicleType

@DrawableRes
fun stockDrawableForVehicleType(vehicleType: VehicleType?): Int = when (vehicleType) {
    VehicleType.CAR -> R.drawable.stock_car
    VehicleType.BIKE -> R.drawable.stock_motorcycle
    null -> R.drawable.myride_vehicle_hero
}

@Composable
fun VehicleArtworkImage(
    vehicleType: VehicleType?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    Image(
        painter = painterResource(id = stockDrawableForVehicleType(vehicleType)),
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun VehicleArtworkImage(
    vehicle: VehicleEntity?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    VehicleArtworkImage(
        vehicleType = vehicle?.resolvedVehicleType(),
        contentDescription = vehicle?.name ?: "Vehicle",
        modifier = modifier,
        contentScale = contentScale
    )
}
