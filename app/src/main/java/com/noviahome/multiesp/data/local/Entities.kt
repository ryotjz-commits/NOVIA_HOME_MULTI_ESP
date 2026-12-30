package com.noviahome.multiesp.data.local

import androidx.room.*

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val host: String,
    val port: Int = 1883,
    val username: String = "",
    val password: String = "",
    val clientId: String,
    val useSSL: Boolean = false,
    val useWebSocket: Boolean = false,
    val cleanSession: Boolean = true,
    val keepAlive: Int = 60,
    val status: String = "DISCONNECTED"
)

@Entity(tableName = "topic_groups", foreignKeys = [ForeignKey(entity = AccountEntity::class, parentColumns = ["id"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE)], indices = [Index("accountId")])
data class TopicGroupEntity(
    @PrimaryKey val id: String,
    val accountId: String,
    val name: String,
    val baseTopic: String,
    val icon: String = "devices",
    val color: String = "#00BCD4"
)

@Entity(tableName = "components", foreignKeys = [ForeignKey(entity = TopicGroupEntity::class, parentColumns = ["id"], childColumns = ["topicGroupId"], onDelete = ForeignKey.CASCADE)], indices = [Index("topicGroupId"), Index("subscribeTopic")])
data class ComponentEntity(
    @PrimaryKey val id: String,
    val topicGroupId: String,
    val name: String,
    val type: String = "TEXT_DISPLAY",
    val publishTopic: String = "",
    val subscribeTopic: String = "",
    val payloadOn: String = "ON",
    val payloadOff: String = "OFF",
    val payloadFormat: String = "RAW_TEXT",
    val jsonPath: String = "",
    val valueOn: String = "1",
    val valueOff: String = "0",
    val minValue: Float = 0f,
    val maxValue: Float = 100f,
    val unit: String = "",
    val qos: Int = 0,
    val retained: Boolean = false,
    val icon: String = "widgets",
    val colorActive: String = "#00BCD4",
    val colorInactive: String = "#64748B"
)

@Entity(tableName = "panels", foreignKeys = [ForeignKey(entity = ComponentEntity::class, parentColumns = ["id"], childColumns = ["componentId"], onDelete = ForeignKey.CASCADE)], indices = [Index("componentId")])
data class PanelEntity(
    @PrimaryKey val id: String,
    val componentId: String,
    val size: String = "1x1",
    val sortOrder: Int = 0,
    val showLabel: Boolean = true,
    val showValue: Boolean = true,
    val customLabel: String = ""
)

@Entity(tableName = "mqtt_logs", indices = [Index("accountId"), Index("timestamp")])
data class MqttLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val accountId: String,
    val accountName: String,
    val topic: String,
    val payload: String,
    val direction: String
)
