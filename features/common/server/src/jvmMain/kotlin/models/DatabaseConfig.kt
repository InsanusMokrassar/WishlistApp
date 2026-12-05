package dev.inmo.wishlist.features.common.server.models

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import org.jetbrains.exposed.v1.jdbc.Database
import org.postgresql.Driver
import org.sqlite.JDBC
import org.sqlite.SQLiteConfig
import org.sqlite.SQLiteOpenMode
import java.sql.Connection
import java.sql.DriverManager

const val defaultDatabaseParamsName = "defaultDatabase"
inline val Map<String, Any>.database: Database?
    get() = (get(defaultDatabaseParamsName) as? DatabaseConfig) ?.database

@Serializable
data class DatabaseConfig(
    val url: String = "jdbc:postgresql://localhost:5432/tablet",
    val driver: String = if (url.startsWith("jdbc:sqlite:")) {
        JDBC::class.java.name
    } else {
        Driver::class.java.name
    },
    val username: String = "",
    val password: String = ""
) {
    @Transient
    val database: Database = if (driver == JDBC::class.java.name) {
        val config = SQLiteConfig().apply {
            enforceForeignKeys(true)
            setOpenMode(SQLiteOpenMode.FULLMUTEX)
            transactionMode = SQLiteConfig.TransactionMode.EXCLUSIVE
        }
        Database.connect(
            getNewConnection = { DriverManager.getConnection(url, config.toProperties()) },
            databaseConfig = org.jetbrains.exposed.v1.core.DatabaseConfig {
                defaultIsolationLevel = Connection.TRANSACTION_SERIALIZABLE
            }
        )
    } else {
        Database.connect(url, driver, username, password)
    }
}
