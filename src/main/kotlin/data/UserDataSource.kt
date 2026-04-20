package com.example.data

import com.example.Model.User
import io.ktor.http.Url
import kotlinx.coroutines.Dispatchers
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.Op
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.SqlExpressionBuilder
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.select
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.jetbrains.exposed.sql.transactions.transaction
import java.math.BigDecimal

class UserDataSource(database: Database) {
    object Users : Table() {
        val id = text(name = "id")
        val name = varchar("name", 50)
        val email = varchar("email", 80)
        val password = text("password").nullable()
        override val primaryKey = PrimaryKey(id)
    }

    init {
        transaction(database) {
            SchemaUtils.create(Users)
        }
    }

    suspend fun insertUser(user: User): String {
        return newSuspendedTransaction(Dispatchers.IO) {
            Users.insert {
                it[id] = user.id
                it[name] = user.name
                it[email] = user.email
                it[password] = user.password
            } get Users.id // This magic line grabs the newly generated auto-increment ID and returns it!
        }
    }

    suspend fun getUserById(userId: String): User? {
        return newSuspendedTransaction(Dispatchers.IO) {
            // 'eq' is Exposed's way of writing '==' in SQL
            val row = Users.selectAll().where { Users.id eq userId }.singleOrNull()

            // If the row exists, convert it to our data class. Otherwise, return null.
            if (row != null) {
                rowToUser(row)
            } else {
                null
            }
        }
    }

    suspend fun deleteUser(userId: String): Boolean {
        return newSuspendedTransaction(Dispatchers.IO) {
            // .deleteWhere() returns the number of rows that were successfully deleted
            val deletedRowCount = Users.deleteWhere { Users.id eq userId }

            // Return true if exactly 1 row was deleted, false if the user wasn't found
            deletedRowCount > 0
        }
    }

    private fun rowToUser(row: ResultRow): User {
        return User(
            id = row[Users.id],
            name = row[Users.name],
            email = row[Users.email],
            password = row[Users.password]
        )
    }
}

