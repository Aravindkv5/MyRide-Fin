package com.myride.vehicletracker.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class VehicleType(val displayName: String) {
    CAR("Car"),
    BIKE("Bike");

    val isTwoWheeler: Boolean
        get() = this == BIKE

    companion object {
        fun fromStored(value: String?): VehicleType? = when {
            value == null -> null
            value.equals("CAR", ignoreCase = true) ||
                value.equals("SUV", ignoreCase = true) -> CAR
            value.equals("BIKE", ignoreCase = true) ||
                value.equals("MOTORCYCLE", ignoreCase = true) ||
                value.equals("SCOOTER", ignoreCase = true) -> BIKE
            else -> null
        }
    }
}

enum class FuelType(
    val displayName: String,
    val unitLabel: String,
    val shortUnit: String,
    val efficiencyUnit: String,
    val primaryRecordKind: String
) {
    PETROL("Petrol", "Litres", "L", "km/L", "Fuel"),
    ELECTRIC("Electric", "Energy", "kWh", "km/kWh", "Charging"),
    DIESEL("Diesel", "Litres", "L", "km/L", "Fuel"),
    CNG("CNG", "Kilograms", "kg", "km/kg", "Fuel"),
    HYBRID("Hybrid", "Litres", "L", "km/L", "Fuel");

    val isElectric: Boolean get() = this == ELECTRIC

    companion object {
        fun fromStored(value: String): FuelType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PETROL
    }
}

object RecordCategories {
    const val FUEL = "Fuel"
    const val CHARGING = "Charging"
    const val SERVICE = "Service"
    const val REPAIR = "Repair"
    const val INSURANCE = "Insurance"
    const val TAX = "Tax & PUC"
    const val TOLL_PARKING = "Toll & Parking"
    const val WASH = "Wash & Care"
    const val ACCESSORIES = "Accessories"
    const val OTHER = "Other"

    fun allForVehicle(fuelType: FuelType): List<String> = listOf(
        fuelType.primaryRecordKind,
        SERVICE,
        REPAIR,
        INSURANCE,
        TAX,
        TOLL_PARKING,
        WASH,
        ACCESSORIES,
        OTHER
    )

    fun isEnergyKind(kind: String): Boolean =
        kind.equals(FUEL, ignoreCase = true) || kind.equals(CHARGING, ignoreCase = true)

    fun isMaintenanceKind(kind: String): Boolean =
        kind.equals(SERVICE, ignoreCase = true) || kind.equals(REPAIR, ignoreCase = true)

    fun supportsInvoice(kind: String): Boolean =
        kind.equals(SERVICE, ignoreCase = true) || kind.equals(ACCESSORIES, ignoreCase = true)
}

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val makeModel: String = "",
    val year: Int = 2024,
    val fuelType: String = FuelType.PETROL.name,
    val tankOrBatteryCapacity: Double = 0.0,
    val licensePlate: String = "",
    val initialOdometerKm: Double = 0.0,
    val vehicleType: String = VehicleType.CAR.name,
    val imagePath: String = "",
    val isDeleted: Boolean = false,
    val syncPending: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun resolvedFuelType(): FuelType = FuelType.fromStored(fuelType)

    fun resolvedVehicleType(): VehicleType {
        VehicleType.fromStored(vehicleType)?.let { return it }
        val combined = "$name $makeModel".lowercase()
        return when {
            combined.contains("bike") || combined.contains("motorcycle") ||
                combined.contains("scooter") || combined.contains("ather") ||
                combined.contains("activa") || combined.contains("gixxer") ||
                combined.contains("cb350") || combined.contains("enfield") ||
                combined.contains("duke") || combined.contains("pulsar") ||
                combined.contains("apache") || combined.contains("vida") -> VehicleType.BIKE
            else -> VehicleType.CAR
        }
    }
}

@Entity(tableName = "vehicle_records")
data class VehicleRecord(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val vehicleId: String = "",
    val kind: String = RecordCategories.FUEL,
    val date: String = "",
    val odometerKm: Double = 0.0,
    val quantity: Double = 0.0,
    val unitPrice: Double = 0.0,
    val amount: Double = 0.0,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val title: String = "",
    val place: String = "",
    val paymentMethod: String = "UPI",
    val isFullTank: Boolean = true,
    val missedPrevious: Boolean = false,
    val invoicePath: String = "",
    val invoiceName: String = "",
    val isDeleted: Boolean = false,
    val syncPending: Boolean = true
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val vehicleId: String = "",
    val title: String = "",
    val category: String = RecordCategories.SERVICE,
    val dueOdometerKm: Double? = null,
    val intervalKm: Double? = null,
    val dueDate: String? = null,
    val intervalMonths: Int? = null,
    val estimatedCost: Double = 0.0,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val lastCompletedDate: String? = null,
    val lastCompletedOdometerKm: Double? = null,
    val isDeleted: Boolean = false,
    val syncPending: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)
