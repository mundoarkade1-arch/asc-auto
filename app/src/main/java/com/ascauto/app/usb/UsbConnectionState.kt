package com.ascauto.app.usb

enum class UsbConnectionState(
    val title: String,
    val description: String,
    val confidence: String,
    val recommendation: String
) {
    HOST_DEVICE_VISIBLE(
        "Dispositivo USB visivel em modo Host",
        "UsbManager enumerou dispositivo(s) conectado(s) ao telefone em modo Host.",
        "Alta para a enumeracao; nao identifica por si so a Kinup ou uma sessao Android Auto.",
        "Confira VID/PID e descritores no relatorio antes de testar comunicacao."
    ),
    ACCESSORY_MODE_VISIBLE(
        "Acessorio USB visivel",
        "UsbManager enumerou um UsbAccessory. O acessorio atua como Host e o Android como dispositivo.",
        "Alta para o objeto UsbAccessory retornado; nao comprova Android Auto.",
        "Confira fabricante/modelo e permissao no relatorio; nao abra o descritor sem necessidade."
    ),
    USB_POWER_PRESENT_ROLE_UNKNOWN(
        "Energia USB observada; funcao de dados desconhecida",
        "BatteryManager indicou alimentacao USB. Isso nao prova que dados USB foram configurados.",
        "Media para a fonte de energia; baixa para a funcao de dados.",
        "Verifique o cabo e a porta. O ASC Auto nao consegue consultar publicamente a funcao USB negociada."
    ),
    NO_HOST_OR_ACCESSORY_VISIBLE(
        "Nenhum dispositivo Host/Accessory visivel",
        "As APIs publicas nao retornaram UsbDevice nem UsbAccessory. Isso nao prova desconexao fisica; o telefone pode estar como periferico USB.",
        "Alta para a ausencia desses objetos; baixa para concluir o estado fisico.",
        "Nao interprete lista vazia como falha. Para papel/configuracao, use diagnostico do sistema autorizado por ADB."
    ),
    PUBLIC_OBSERVATION_INCOMPLETE(
        "Observacao USB incompleta",
        "As APIs publicas nao forneceram dados suficientes sobre energia e nao enumeraram objetos USB.",
        "Baixa para o estado fisico.",
        "Atualize a tela e tente novamente. Se persistir, registre o dispositivo e a versao Android."
    );

    companion object {
        fun classify(
            hostDeviceCount: Int,
            accessoryCount: Int,
            powerSource: UsbPowerSource,
            batteryObservationAvailable: Boolean
        ): UsbConnectionState = when {
            hostDeviceCount > 0 -> HOST_DEVICE_VISIBLE
            accessoryCount > 0 -> ACCESSORY_MODE_VISIBLE
            powerSource == UsbPowerSource.USB -> USB_POWER_PRESENT_ROLE_UNKNOWN
            !batteryObservationAvailable -> PUBLIC_OBSERVATION_INCOMPLETE
            else -> NO_HOST_OR_ACCESSORY_VISIBLE
        }
    }
}

enum class UsbPowerSource {
    USB,
    AC,
    WIRELESS,
    DOCK,
    OTHER,
    UNPLUGGED,
    UNKNOWN
}

enum class UsbChargingState {
    CHARGING,
    DISCHARGING,
    NOT_CHARGING,
    FULL,
    UNKNOWN
}

data class UsbHostDeviceObservation(
    val deviceName: String,
    val vendorId: Int,
    val productId: Int,
    val deviceClass: Int,
    val deviceSubclass: Int,
    val interfaceCount: Int,
    val permissionGranted: Boolean
)

data class UsbAccessoryObservation(
    val manufacturer: String?,
    val model: String?,
    val version: String?,
    val permissionGranted: Boolean
)

data class UsbConnectionObservation(
    val observedAtMs: Long,
    val monotonicNanos: Long,
    val hostDevices: List<UsbHostDeviceObservation>,
    val accessories: List<UsbAccessoryObservation>,
    val powerSource: UsbPowerSource,
    val chargingState: UsbChargingState,
    val batteryPluggedRaw: Int?,
    val batteryObservationAvailable: Boolean,
    val hostModeSupported: Boolean,
    val accessoryModeSupported: Boolean
) {
    val state: UsbConnectionState
        get() = UsbConnectionState.classify(
            hostDevices.size,
            accessories.size,
            powerSource,
            batteryObservationAvailable
        )

    val hasPublicUsbSignal: Boolean
        get() = hostDevices.isNotEmpty() ||
            accessories.isNotEmpty() ||
            powerSource == UsbPowerSource.USB

    fun fingerprint(): String = listOf(
        state.name,
        powerSource.name,
        chargingState.name,
        hostDevices.joinToString(",") {
            "${it.deviceName}:${it.vendorId}:${it.productId}:${it.permissionGranted}"
        },
        accessories.joinToString(",") {
            "${it.manufacturer}:${it.model}:${it.version}:${it.permissionGranted}"
        }
    ).joinToString("|")
}
