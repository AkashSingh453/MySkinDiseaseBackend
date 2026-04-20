package com.example

import at.favre.lib.crypto.bcrypt.BCrypt
import com.example.Auths.GoogleTokenRequest
import com.example.Auths.JWTConfig
import com.example.Auths.OauthResponse
import com.example.Auths.UserInfo
import com.example.Auths.fetchGoogleuserInfo
import com.example.Auths.generateToken
import com.example.Auths.userDb
import com.example.Model.User
import com.example.data.DatabaseFactory
import com.example.data.UserDataSource
import com.example.helpers.OnnxClassifier
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import io.ktor.http.*
import io.ktor.http.content.*
import io.ktor.resources.*
import io.ktor.server.application.*
import io.ktor.server.auth.OAuthAccessTokenResponse
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import io.ktor.server.http.content.LocalPathContent
import io.ktor.server.http.content.file
import io.ktor.server.http.content.react
import io.ktor.server.http.content.singlePageApplication
import io.ktor.server.http.content.staticFiles
import io.ktor.server.http.content.staticResources
import io.ktor.server.http.content.staticZip
import io.ktor.server.plugins.ratelimit.RateLimitName
import io.ktor.server.plugins.ratelimit.rateLimit
import io.ktor.server.request.*
import io.ktor.server.resources.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.sessions.clear
import io.ktor.server.sessions.sessions
import io.ktor.server.sessions.set
import io.ktor.server.sse.sse
import io.ktor.server.websocket.webSocket
import io.ktor.sse.ServerSentEvent
import io.ktor.util.cio.*
import io.ktor.util.collections.ConcurrentMap
import io.ktor.utils.io.*
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession
import io.ktor.websocket.close
import io.ktor.websocket.readText
import io.ktor.websocket.send
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import java.io.File
import java.nio.file.Files
import java.nio.file.Paths
import java.time.LocalTime
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import kotlin.collections.emptyList
import kotlin.collections.mapOf
import kotlin.io.path.exists

fun Application.configureRouting(config: JWTConfig, httpClient: io.ktor.client.HttpClient) {
    val databaseFactory = DatabaseFactory()
    val userDatasource = UserDataSource(databaseFactory.database)
    databaseFactory.database

    val classifier = OnnxClassifier("model.onnx")

    routing {

        sse("events"){
            repeat(6){
                send(ServerSentEvent("Event $it"))
                delay(1000)
            }
        }
        val onlineusers = ConcurrentHashMap<String , WebSocketSession>()

        webSocket("chat") {
            val username = call.request.queryParameters["username"] ?: run {
               this.close(CloseReason(CloseReason.Codes.CANNOT_ACCEPT,"no ursr"))
                return@webSocket
            }
            onlineusers[username] = this
            send("You are connected")
            try {
                incoming.consumeEach { frame->
                    if( frame is Frame.Text){
                        val message = Json.decodeFromString<Message>(frame.readText())
                        if( message.to.isNullOrBlank()){
                            onlineusers.values.forEach{
                                it.send("$username : ${message.text}")
                            }
                        }else{
                            val session = onlineusers[message.to]

                            session?.send("$username : ${message.text}")
                        }
                    }
                }
            }

            finally {
                onlineusers.remove(username)
                this.close()
            }


        }

        OAuth(httpClient, userDatasource, config)

        AndroidOauth(userDatasource, config)

        JwtAuth(config , userDatasource)

        authenticate("jwt-auth") {
            get("") {
                val principal = call.principal<JWTPrincipal>()
                val userName = principal?.payload?.getClaim("username")?.asString()
                val expires = principal?.expiresAt?.time?.minus(System.currentTimeMillis())
                call.respondText("Hello , $userName expies at $expires ms", ContentType.Text.Plain)
            }
        }

        authenticate("jwt-auth") {
            post("user/create") {
                val principal = call.principal<JWTPrincipal>()
                val userName = principal?.payload?.getClaim("username")?.asString()
                val expires = principal?.expiresAt?.time?.minus(System.currentTimeMillis())
                call.respondText("Hello , $userName expies at $expires ms", ContentType.Text.Plain)
            }
        }

        authenticate("jwt-auth") {
            post("Upload") {
                try {
                    val time = LocalTime.now()
//            val file = File("uploads/help.mp4").apply {
//                parentFile.mkdirs()
//            }
                    val file = File.createTempFile("help${time}", ".jpg")
                    val channel = call.receiveChannel()
                    channel.copyAndClose(file.writeChannel())
                    val byteArray : ByteArray = file.readBytes()
                    Files.deleteIfExists(file.toPath())
                    val logits = classifier.predict(byteArray)
                    call.respond(Pair(byteArray,logits))
                }catch (e: Exception) {
                    // 1. Print the full error to your server's console
                    e.printStackTrace()

                    // 2. Send the exact error message back to your Android app so you can see it!
                    call.respond(
                        HttpStatusCode.InternalServerError,
                        "Crash reason: ${e.message} \nCause: ${e.cause}"
                    )
                }
            }
        }

        //  SessionAuth()
//        Serving_Content()
//        Serving_from_Zip()
//        // url encoded
//        post("checkout") {
//            val formData = call.receiveParameters()
//            val productId = formData["productId"]
//            val quantity = formData["quantity"]
//            call.respondText("Checking out!", ContentType.Application.FormUrlEncoded)
//        }
//        Different_Responses()
//        // multipart url
//        Multiform()
    //       UploadingFiles()
//        RateLimiting()
//        learn()
//        accountRoutes()
    }

}
@Serializable
data class Message(
    val text : String,
    val to : String ?= null
)

fun Route.userRoutes() {
    route("users") {
        get("") {

        }
        post("create") {

        }
        delete(""){

        }
        put(""){

        }
    }
}

private fun Routing.AndroidOauth(
    userDataSource: UserDataSource,
    config: JWTConfig
) {
    val verifier = GoogleIdTokenVerifier.Builder(
        GoogleNetHttpTransport.newTrustedTransport(),
        GsonFactory.getDefaultInstance()
    )
        // CRITICAL: This must match the exact Client ID you used in the Android app
        .setAudience(Collections.singletonList(System.getenv("GOOGLE_CLIENT_ID")))
        .build()


    post("/api/auth/google") {
        val request = call.receiveNullable<GoogleTokenRequest>() ?: return@post call.respond(HttpStatusCode.BadRequest)

        try {
            // 1. Verify the token signature is mathematically valid
            val googleIdToken = verifier.verify(request.idToken)

            if (googleIdToken != null) {
                val payload = googleIdToken.payload
                // 2. Extract the user's secure data directly from the token!
                val userId = payload.subject // Google's unique ID for this user
                val email = payload.email
                val name = payload["name"] as? String ?: "Unknown"

                // 3. Save or update the user in your database
                UserInfo(userId = userId, email = email, name = name)
                val fet = userDataSource.getUserById(userId)
                if (fet == null)  userDataSource.insertUser(User(userId, name, email , null ) )

                val yourAppJwt = generateToken(config, userId)
                call.respond(
                    HttpStatusCode.OK,
                    OauthResponse(userId, email, name, yourAppJwt)
                )

            } else {
                call.respond(HttpStatusCode.Unauthorized, "Invalid Google ID Token")
            }
        } catch (e: Exception) {
            application.environment.log.error("Token verification failed", e)
            call.respond(HttpStatusCode.InternalServerError, "Failed to verify token")
        }
    }
}

private fun Routing.OAuth(
    httpClient: io.ktor.client.HttpClient,
    userDataSource: UserDataSource,
    config: JWTConfig
) {
    authenticate("google-oauth") {
        get("login") {

        }
        get("callback") {
            val priciple: OAuthAccessTokenResponse.OAuth2? = call.principal()
            if (priciple == null) {
                call.respondText("AuthFailed", status = HttpStatusCode.Unauthorized)
                return@get
            }
            val accessToken = priciple.accessToken
            val userInfo = fetchGoogleuserInfo(httpClient, accessToken)
            if (userInfo != null) {
                userDataSource.insertUser(User(userInfo.userId, userInfo.name, userInfo.email , null ) )
                val token = generateToken(config, userInfo.userId)
                call.respond(OauthResponse(userInfo.userId ,userInfo.email ,userInfo.name,token))
            } else {
                println(userInfo.toString())
                call.respond(HttpStatusCode.InternalServerError)
            }
        }
    }
}

private fun Routing.JwtAuth(config: JWTConfig , userDataSource: UserDataSource) {

    post("signup") {
        val requestData = call.receive<AuthRequest>()
        val res = userDataSource.getUserById(requestData.username)
        if (res != null) {
            call.respondText("User already exists")
        } else {
            val hashedPassword = BCrypt.withDefaults().hashToString(12, requestData.password.toCharArray())
            userDataSource.insertUser(User(requestData.username , name =  requestData.username , email = requestData.username , password = hashedPassword  ))
            val token = generateToken(config, username = requestData.username)
            call.respond(mapOf("token" to token))
        }
    }

    post("login") {
        val requestData = call.receive<AuthRequest>()
        val res = userDataSource.getUserById(requestData.username)
        val storedpassword = if (res != null) res.password
        else return@post call.respondText("user doesn't exist", status = HttpStatusCode.Unauthorized)
        val result = BCrypt.verifyer().verify(requestData.password.toCharArray(), storedpassword)

        // 3. Check the result
        if (result.verified) {
            val token = generateToken(config, username = requestData.username)
            call.respond(mapOf("token" to token))
        } else {
            call.respond(HttpStatusCode.Unauthorized)
        }
    }
}

private fun Routing.SessionAuth() {
    val usersDb = mutableMapOf<String, String>()

    post("signup") {
        val requestData = call.receive<AuthRequest>()
        if (usersDb.containsKey(requestData.username)) {
            call.respondText("User already exists")
        } else {
            usersDb[requestData.username] = requestData.password
            call.sessions.set(UserSession(requestData.username))
            call.respondText("User Signed up", status = HttpStatusCode.Created)
        }
    }

    post("login") {
        val requestData = call.receive<AuthRequest>()
        val storedpassword = if (usersDb.containsKey(requestData.username)) usersDb[requestData.username]
        else return@post call.respondText("user doesn't exist", status = HttpStatusCode.Unauthorized)

        if (storedpassword == requestData.password) {
            call.sessions.set(UserSession(requestData.username))
            call.respondText("User Logged IN", status = HttpStatusCode.OK)
        }
    }

    post("logout") {
        call.sessions.clear<UserSession>()
        call.respondText("User Logged OUT", status = HttpStatusCode.OK)
    }

    authenticate("session-auth") {
        get("") {
            val userName = call.principal<UserSession>()?.username
            call.respondText("Hello , $userName", ContentType.Text.Plain)
        }
    }
}

@Serializable
data class AuthRequest(
    val username: String,
    val password: String
)

private fun Routing.Serving_from_Zip() {
    staticZip("zips", "uploads", zip = Paths.get("zips/uploads.zip"))

    singlePageApplication {
        react("react-app-path")
    }
}

private fun Routing.RateLimiting() {
    rateLimit(RateLimitName("public")) {
        post("product") {
            val requestlef = call.response.headers["X-RateLimit-Remaining"]
            val product = call.receiveNullable<Product>() ?: return@post call.respond(HttpStatusCode.BadRequest)
            requestlef?.let { call.respond(Product(product.name, product.category, it.toInt())) }
            call.respond(HttpStatusCode.Unauthorized)
        }
    }
}

private fun Routing.UploadingFiles() {
    post("channel") {
        val channel = call.receiveChannel()
        val text = channel.readRemaining().readText()
        call.respond(GreetResponse(data = "hello $text"))
    }
    post("Upload") {
        val time = LocalTime.now()
        val file = File("uploads/help.mp4").apply {
            parentFile.mkdirs()
        }
        File.createTempFile("help${time}", ".jpg")
//            val byteArray = call.receive<ByteArray>()
//            file.writeBytes(byteArray)

//            val stream = call.receiveStream()
//            FileOutputStream(file).use { out ->
//                stream.copyTo(out , bufferSize = 16 * 1024)
//            }

        val channel = call.receiveChannel()
        channel.copyAndClose(file.writeChannel())
        call.respond(GreetResponse(file.absolutePath))
    }
}

private fun Routing.Multiform() {
    post("multiform") {
        val data = call.receiveMultipart(
            formFieldLimit = 1024 * 1024 * 50
        )
        val fields = mutableMapOf<String, MutableList<String>>()
        data.forEachPart { part ->
            when (part) {
                is PartData.FormItem -> {
                    val key = part.name ?: return@forEachPart
                    fields.getOrPut(key) { mutableListOf() }.add(part.value)
                    part.dispose()
                }

                is PartData.FileItem -> {
                    val key = part.name ?: return@forEachPart
                    val filename = part.originalFileName ?: return@forEachPart
                    fields.getOrPut(key) { mutableListOf() }.add(filename)
                    val file = File("upload/$filename").apply {
                        parentFile?.mkdirs()
                    }
                    part.provider().copyAndClose(file.writeChannel())
                    part.dispose()
                }

                else -> {}
            }
        }
        call.respondText("$fields")
    }
}

private fun Routing.Different_Responses() {
    route("/p", HttpMethod.Post) {
        post {
            val product = call.receiveNullable<Product>() ?: return@post call.respond(HttpStatusCode.BadRequest)
            println(product)
            call.respond(HttpStatusCode.OK, product)
        }
    }
    get("stream") {
        val fileName = call.request.queryParameters["fileName"] ?: ""
        val file = File("uploads/$fileName")
        if (!file.exists()) return@get call.respond(HttpStatusCode.NotFound)
        call.respondFile(file)
    }
    get("download") {
        val fileName = call.request.queryParameters["fileName"] ?: ""
        val file = File("uploads/$fileName")
        if (!file.exists()) return@get call.respond(HttpStatusCode.NotFound)

        call.response.header(
            HttpHeaders.ContentDisposition,
            ContentDisposition.Attachment.withParameter(
                ContentDisposition.Parameters.FileName,
                fileName
            ).toString()
        )
        call.respondFile(file)
    }
    get("fileFrom") {
        val fileName = call.request.queryParameters["fileName"] ?: ""
        val filePath = java.nio.file.Path.of("uploads/$fileName")
        if (!filePath.exists()) return@get call.respond(HttpStatusCode.NotFound)
        call.respond(LocalPathContent(filePath))
    }
    get("status") {
        call.response.status(HttpStatusCode.OK)
    }
    get("CustomStatus") {
        call.response.status(HttpStatusCode(123, "pedekdpekde"))
    }
    get("headers") {
        call.response.headers.append(
            HttpHeaders.ETag, "jd"
        )
        call.response.header(HttpHeaders.ETag, "cfcfdcf")
        call.response.header("ppppp", "cfcfdcf")
        call.respond(HttpStatusCode.OK)
    }
    get("cookies") {
        call.response.cookies.append(
            "newCookie", "dijejdnoe"
        )
        call.respond(HttpStatusCode.OK)
    }

    get("redirect") {
        call.respondRedirect("moved")
    }
    get("moved") {
        call.respond(HttpStatusCode.OK, "Swsww")
    }
}

@Serializable
data class Product(
    val name: String,
    val category: String,
    val price: Int
)

@Serializable
data class GreetResponse(val data: String)


@Resource("blogs")
class Blogs(val sort: String? = "new") {

    @Resource("{id}")
    data class Blog(val parent: Blogs = Blogs(), val id: String)

    @Resource("{bd}")
    data class vlog(val parent: Blogs = Blogs(), val bd: String)

}

fun Route.accountRoutes() {
    route("accounts") {
        route("users") {
            get("{id}") {

            }
            post("") { }
            patch("{id}") {

            }
        }
        route("auth") {
            post("login") { }
            post("signup") { }
        }
    }
}

fun Route.learn() {
    get("/") {
        // Must send valid JSON
        call.respondText("{\"data\": \"Hello World!\"}", ContentType.Application.Json)
    }

    get("blogs/{id}") {
        val id = call.pathParameters["id"]
        val q1 = call.queryParameters["q1"]
        val q2 = call.queryParameters["q2"]
        call.respondText("{\"data\": \"${id} , ${q1} ${q2}\"}", ContentType.Application.Json)
    }

    get(Regex(".+/test")) {
        call.respondText("{\"data\": \"testapi response\"}", ContentType.Application.Json)
    }

    get(Regex("api/(?<apiVersion>v[1-5])/users")) {
        val version = call.pathParameters["apiVersion"]
        //   call.respondText("{\"data\": \"$version\"}", ContentType.Application.Json)
        if (version == "v1") call.respondText("{\"data\": \"$version\"}", ContentType.Application.Json)
        else call.respondText("{\"data\": \"pppppp\"}", ContentType.Application.Json)
    }

    get<Blogs> { blogs ->
        val sort = blogs.sort
        call.respondText("sort Order(${sort})", ContentType.Application.Json)
    }

    delete<Blogs.Blog> { blog ->
        blog.id
        val sort = blog.parent.sort
        call.respond("$sort deleted")
    }
}

fun Routing.Serving_Content() {
    staticResources("static", "static") {

        // no html needed after this
        extensions("html")
    }

    staticFiles("uploads", File("uploads")) {
        exclude { file ->
            file.path.contains("mp4")
        }
        contentType { file ->
            when (file.name) {
                "index.txt" -> ContentType.Text.Html
                else -> null
            }
        }
        cacheControl { file ->
            // in the cache for a given period of time
//            when(file.name){
//                "index.txt" ->  listOf(CacheControl.MaxAge(10000))
//                else -> emptyList()
//            }
            // always in the cache
            when (file.name) {
                "index.txt" -> listOf(Immutable)
                else -> emptyList()
            }

            //  listOf(CacheControl.MaxAge(10000))
        }

        modify { file, call ->
            call.response.header("Filename", file.name)
        }
    }
}


object Immutable : CacheControl(null) {
    override fun toString(): String {
        return "immutable"
    }
}