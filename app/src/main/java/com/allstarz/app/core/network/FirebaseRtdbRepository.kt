package com.allstarz.app.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.allstarz.app.core.data.OnlinePlayerCacheEntity
import com.allstarz.app.core.model.ArtistState
import com.allstarz.app.core.model.DramaEvent
import com.allstarz.app.core.model.SocialCommentRecord
import com.allstarz.app.core.model.SocialPostRecord
import com.allstarz.app.core.model.StageDesignState
import com.google.firebase.FirebaseApp
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RemoteFeaturingRecord(
    val id: String,
    val fromPlayerId: String,
    val fromArtistName: String,
    val toPlayerId: String,
    val toArtistName: String,
    val songId: String,
    val songTitle: String,
    val fee: Long,
    val revenueSplit: Int,
    val rightsSplit: Int,
    val versesCount: Int,
    val counterFee: Long,
    val counterRevenueSplit: Int,
    val counterRightsSplit: Int,
    val counterVersesCount: Int,
    val conditions: String,
    val conceptNote: String,
    val trackMode: String,
    val status: String,
    val createdAt: Long
)

data class RemoteDmInboxItem(
    val convId: String,
    val lastMsgId: String,
    val fromPlayerId: String,
    val fromName: String,
    val text: String,
    val timeLabel: String,
    val createdAt: Long
)

data class RemotePrivateMessage(
    val id: String,
    val fromPlayerId: String,
    val toPlayerId: String,
    val fromName: String,
    val text: String,
    val timeLabel: String,
    val createdAt: Long
)

/**
 * Native Android Firebase Realtime Database client for the EXISTING `all-starz-online` project
 * (exact 13 nodes matching `index.html`).
 * Monitors `.info/connected` + ConnectivityManager to expose `isFirebaseConnected: StateFlow<Boolean>`
 * and keeps real-time multiplayer streams (players, posts, featurings, DMs) synchronized.
 */
object FirebaseRtdbRepository {
    const val DATABASE_URL = "https://all-starz-online-default-rtdb.firebaseio.com"

    // Exact 13 nodes from index.html
    object Nodes {
        const val PLAYERS = "players"
        const val POSTS = "posts"
        const val FEATURINGS = "featurings"
        const val MESSAGES = "messages"
        const val DM_INBOX = "dmInbox"
        const val LABELS = "labels"
        const val LABEL_APPLICATIONS = "labelApplications"
        const val LABEL_PAYOUTS = "labelPayouts"
        const val BEEFS = "beefs"
        const val AWARDS = "awards"
        const val ARTIST_FOLLOWS = "artistFollows"
        const val SOUND_TRENDS = "soundTrends"
        const val DRAMAS = "dramas"
        const val STAGE_DESIGNS = "stageDesigns"
        const val EMPIRE_SYNC = "empireState"
    }

    private val _isFirebaseConnected = MutableStateFlow(false)
    val isFirebaseConnected: StateFlow<Boolean> = _isFirebaseConnected.asStateFlow()
    val isConnected: StateFlow<Boolean> = isFirebaseConnected

    private val _pendingQueue = MutableStateFlow(0)
    val pendingQueue: StateFlow<Int> = _pendingQueue.asStateFlow()

    private val _lastSyncAt = MutableStateFlow(0L)
    val lastSyncAt: StateFlow<Long> = _lastSyncAt.asStateFlow()

    @Volatile
    private var database: FirebaseDatabase? = null

    @Volatile
    private var initialized = false

    private var connectedListener: ValueEventListener? = null
    private var networkCallbackRegistered = false

    private fun safeKey(raw: String): String =
        raw.ifBlank { "unknown" }.replace(Regex("[.#$\\[\\]/]"), "_")

    private fun DataSnapshot.readLong(key: String, default: Long = 0L): Long {
        val raw = child(key).value ?: return default
        return when (raw) {
            is Number -> raw.toLong()
            is String -> raw.toDoubleOrNull()?.toLong() ?: default
            else -> default
        }
    }

    private fun DataSnapshot.readInt(key: String, default: Int = 0): Int =
        readLong(key, default.toLong()).toInt()

    private fun DataSnapshot.readStr(key: String, default: String = ""): String =
        child(key).value?.toString()?.takeIf { it.isNotBlank() } ?: default

    @Synchronized
    fun initializeIfAvailable(context: Context? = null) {
        if (initialized && database != null) {
            runCatching { database?.goOnline() }
            return
        }
        runCatching {
            val appCtx = context?.applicationContext
                ?: runCatching { FirebaseApp.getInstance().applicationContext }.getOrNull()

            val app = if (appCtx != null) {
                FirebaseApp.getApps(appCtx).firstOrNull() ?: FirebaseApp.initializeApp(appCtx)
            } else {
                runCatching { FirebaseApp.getInstance() }.getOrNull()
            } ?: run {
                _isFirebaseConnected.value = false
                return
            }

            val db = database ?: run {
                val instance = runCatching {
                    FirebaseDatabase.getInstance(app, DATABASE_URL)
                }.getOrElse {
                    FirebaseDatabase.getInstance(DATABASE_URL)
                }
                runCatching { instance.setPersistenceEnabled(true) }
                database = instance
                instance
            }

            if (connectedListener == null) {
                val infoRef = db.getReference(".info/connected")
                val listener = object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val online = snapshot.getValue(Boolean::class.java) == true
                        _isFirebaseConnected.value = online
                        if (online) {
                            _pendingQueue.value = 0
                            _lastSyncAt.value = System.currentTimeMillis()
                        }
                    }

                    override fun onCancelled(error: DatabaseError) {
                        _isFirebaseConnected.value = false
                    }
                }
                connectedListener = listener
                infoRef.addValueEventListener(listener)
            }

            if (appCtx != null) {
                registerNetworkObserver(appCtx, db)
            }
            runCatching { db.goOnline() }
            initialized = true
        }.onFailure {
            _isFirebaseConnected.value = false
        }
    }

    private fun registerNetworkObserver(appCtx: Context, db: FirebaseDatabase) {
        if (networkCallbackRegistered) return
        runCatching {
            val cm = appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            val activeCaps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
            val hasNet = activeCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            if (hasNet) {
                runCatching { db.goOnline() }
            }

            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    runCatching { database?.goOnline() }
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    if (networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                        runCatching { database?.goOnline() }
                    }
                }

                override fun onLost(network: Network) {
                    val currentCaps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
                    val stillOnline = currentCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                    if (!stillOnline) {
                        _isFirebaseConnected.value = false
                    }
                }
            })
            networkCallbackRegistered = true
        }
    }

    fun reconnectIfNeeded(context: Context? = null) {
        if (!initialized || database == null) {
            initializeIfAvailable(context)
        } else {
            runCatching { database?.goOnline() }
        }
    }

    fun isReady(): Boolean = database != null

    fun syncPlayer(playerId: String, artist: ArtistState) {
        val db = database ?: return
        if (playerId.isBlank()) return
        val key = safeKey(playerId)
        val now = System.currentTimeMillis()
        val payload = mutableMapOf<String, Any?>(
            "playerId" to key,
            "ownerId" to key,
            "stageName" to artist.stageName.take(40),
            "genre" to artist.genreId.take(24),
            "avatarUrl" to artist.avatarUrl.take(280),
            "fans" to artist.fans.coerceAtLeast(0L),
            "monthlyListeners" to artist.monthlyListeners.coerceAtLeast(0L),
            "totalStreams" to artist.totalStreams.coerceAtLeast(0L),
            "fame" to artist.fame.coerceIn(0, 100),
            "reputation" to artist.reputation.coerceIn(0, 100),
            "concertsPlayed" to artist.concertsPlayed.coerceAtLeast(0),
            "updatedAt" to now
        )
        runCatching {
            db.getReference(Nodes.PLAYERS).child(key).runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    val cur = currentData.value as? Map<*, *>
                    val existingOwner = cur?.get("ownerId")?.toString() ?: cur?.get("playerId")?.toString()
                    if (!existingOwner.isNullOrBlank() && existingOwner != key) {
                        return Transaction.abort()
                    }
                    val prevTs = (cur?.get("updatedAt") as? Number)?.toLong() ?: 0L
                    if (prevTs > now) {
                        return Transaction.abort()
                    }
                    currentData.value = payload
                    return Transaction.success(currentData)
                }

                override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
                    if (error != null) {
                        _pendingQueue.value += 1
                    } else if (committed && _isFirebaseConnected.value) {
                        _lastSyncAt.value = System.currentTimeMillis()
                    }
                }
            })
        }.onFailure {
            _pendingQueue.value += 1
        }
    }

    fun subscribePlayers(onPlayers: (List<OnlinePlayerCacheEntity>) -> Unit): () -> Unit {
        val db = database ?: return {}
        val ref = db.getReference(Nodes.PLAYERS)
        runCatching { ref.keepSynced(true) }
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    val id = child.readStr("playerId").ifBlank { child.key ?: "" }
                    val name = child.readStr("stageName")
                    if (id.isBlank() || name.isBlank()) return@mapNotNull null
                    OnlinePlayerCacheEntity(
                        playerId = id,
                        stageName = name,
                        genre = child.readStr("genre", "pop"),
                        avatarUrl = child.readStr("avatarUrl"),
                        fans = child.readLong("fans", 0L),
                        monthlyListeners = child.readLong("monthlyListeners", 0L),
                        totalStreams = child.readLong("totalStreams", 0L),
                        fame = child.readInt("fame", 0),
                        reputation = child.readInt("reputation", 50),
                        updatedAt = child.readLong("updatedAt", System.currentTimeMillis())
                    )
                }
                onPlayers(list)
            }

            override fun onCancelled(error: DatabaseError) = Unit
        }
        ref.addValueEventListener(listener)
        return { runCatching { ref.removeEventListener(listener) } }
    }

    fun subscribePosts(onPosts: (List<SocialPostRecord>) -> Unit): () -> Unit {
        val db = database ?: return {}
        val ref = db.getReference(Nodes.POSTS)
        runCatching { ref.keepSynced(true) }
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val parsed = snapshot.children.mapNotNull { child ->
                    val id = child.readStr("id").ifBlank { child.key ?: "" }
                    val text = child.readStr("text")
                    if (id.isBlank() || text.isBlank()) return@mapNotNull null
                    val author = child.readStr("authorName", "Artiste")
                    val handle = child.readStr(
                        "authorHandle",
                        "@" + author.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "artiste" }
                    )
                    val commentList = child.child("comments").children.mapNotNull { c ->
                        val cid = c.readStr("id").ifBlank { c.key ?: return@mapNotNull null }
                        val ctext = c.readStr("text")
                        if (ctext.isBlank()) return@mapNotNull null
                        SocialCommentRecord(
                            id = cid,
                            authorName = c.readStr("authorName", "Fan"),
                            authorHandle = c.readStr("authorHandle", "@fan"),
                            text = ctext,
                            likes = c.readInt("likes", 0),
                            timeLabel = c.readStr("timeLabel", "En ligne"),
                            isPlayer = false
                        )
                    }
                    val commentsCount = if (commentList.isNotEmpty()) {
                        commentList.size
                    } else {
                        child.readInt("commentsCount", child.readInt("comments", 0))
                    }
                    val createdAt = child.readLong("createdAt", 0L)
                    createdAt to SocialPostRecord(
                        id = id,
                        platform = child.readStr("platform", "allgram"),
                        authorName = author,
                        authorHandle = handle,
                        isPlayer = false,
                        verified = child.child("verified").getValue(Boolean::class.java) == true,
                        text = text,
                        hashtag = child.readStr("hashtag"),
                        likes = child.readInt("likes", 0),
                        reposts = child.readInt("reposts", 0),
                        comments = commentsCount,
                        views = child.readInt("views", 120),
                        dayOffset = child.readInt("dayOffset", 0),
                        accentHex = child.readStr("accentHex", "#8B5CF6"),
                        category = child.readStr("category", "Musique"),
                        commentItems = commentList
                    )
                }.sortedByDescending { it.first }
                    .take(100)
                    .map { it.second }
                onPosts(parsed)
            }

            override fun onCancelled(error: DatabaseError) = Unit
        }
        ref.addValueEventListener(listener)
        return { runCatching { ref.removeEventListener(listener) } }
    }

    fun togglePostLike(postId: String, playerId: String, addLike: Boolean) {
        val db = database ?: return
        if (postId.isBlank() || playerId.isBlank()) return
        val pKey = safeKey(postId)
        val uKey = safeKey(playerId)
        runCatching {
            db.getReference(Nodes.POSTS).child(pKey).runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    val cur = currentData.value as? MutableMap<String, Any?> ?: return Transaction.success(currentData)
                    @Suppress("UNCHECKED_CAST")
                    val likedBy = (cur["likedBy"] as? MutableMap<String, Any?>)?.toMutableMap() ?: mutableMapOf()
                    val currentLikes = (cur["likes"] as? Number)?.toLong() ?: 0L
                    if (addLike) {
                        if (likedBy[uKey] == null) {
                            likedBy[uKey] = true
                            cur["likes"] = (currentLikes + 1L).coerceAtLeast(0L)
                        }
                    } else if (likedBy[uKey] != null) {
                        likedBy.remove(uKey)
                        cur["likes"] = (currentLikes - 1L).coerceAtLeast(0L)
                    }
                    cur["likedBy"] = likedBy
                    currentData.value = cur
                    return Transaction.success(currentData)
                }

                override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) = Unit
            })
        }
    }

    fun togglePostRepost(postId: String, playerId: String, addRepost: Boolean) {
        val db = database ?: return
        if (postId.isBlank() || playerId.isBlank()) return
        val pKey = safeKey(postId)
        val uKey = safeKey(playerId)
        runCatching {
            db.getReference(Nodes.POSTS).child(pKey).runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    val cur = currentData.value as? MutableMap<String, Any?> ?: return Transaction.success(currentData)
                    @Suppress("UNCHECKED_CAST")
                    val repBy = (cur["repostedBy"] as? MutableMap<String, Any?>)?.toMutableMap() ?: mutableMapOf()
                    val currentReps = (cur["reposts"] as? Number)?.toLong() ?: 0L
                    if (addRepost) {
                        if (repBy[uKey] == null) {
                            repBy[uKey] = true
                            cur["reposts"] = (currentReps + 1L).coerceAtLeast(0L)
                        }
                    } else if (repBy[uKey] != null) {
                        repBy.remove(uKey)
                        cur["reposts"] = (currentReps - 1L).coerceAtLeast(0L)
                    }
                    cur["repostedBy"] = repBy
                    currentData.value = cur
                    return Transaction.success(currentData)
                }

                override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) = Unit
            })
        }
    }

    fun addPostComment(postId: String, comment: SocialCommentRecord) {
        val db = database ?: return
        if (postId.isBlank() || comment.id.isBlank()) return
        val pKey = safeKey(postId)
        runCatching {
            db.getReference(Nodes.POSTS).child(pKey).runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    val cur = currentData.value as? MutableMap<String, Any?> ?: return Transaction.success(currentData)
                    @Suppress("UNCHECKED_CAST")
                    val list = (cur["comments"] as? List<Map<String, Any?>>)?.toMutableList() ?: mutableListOf()
                    if (list.none { it["id"] == comment.id }) {
                        list.add(
                            mapOf(
                                "id" to comment.id,
                                "authorName" to comment.authorName,
                                "authorHandle" to comment.authorHandle,
                                "text" to comment.text,
                                "likes" to comment.likes,
                                "timeLabel" to comment.timeLabel
                            )
                        )
                    }
                    cur["comments"] = list.takeLast(40)
                    currentData.value = cur
                    return Transaction.success(currentData)
                }

                override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) = Unit
            })
        }
    }

    fun publishDramaEvent(playerId: String, evt: DramaEvent) {
        val db = database ?: return
        val key = safeKey(evt.eventId)
        val payload = mapOf(
            "id" to key,
            "playerId" to safeKey(playerId),
            "artistName" to evt.artistName.take(60),
            "type" to evt.type.take(24),
            "title" to evt.title.take(120),
            "hashtag" to evt.hashtag.take(40),
            "severity" to evt.severity.coerceIn(1, 3),
            "buzz_meter" to evt.buzzMeter.coerceIn(0, 100),
            "phase" to evt.currentPhase.coerceIn(1, 4),
            "status" to evt.status.take(16),
            "createdAt" to evt.startTs
        )
        runCatching {
            db.getReference(Nodes.DRAMAS).child(key).setValue(payload)
        }
    }

    fun sendPrivateMessage(
        convId: String,
        msgId: String,
        fromId: String,
        toId: String,
        fromName: String,
        text: String,
        timeLabel: String = "À l'instant"
    ) {
        val db = database ?: run { _pendingQueue.value += 1; return }
        val cKey = safeKey(convId)
        val mKey = safeKey(msgId)
        val now = System.currentTimeMillis()
        val msg = mapOf(
            "id" to mKey,
            "fromPlayerId" to safeKey(fromId),
            "toPlayerId" to safeKey(toId),
            "fromName" to fromName,
            "text" to text,
            "timeLabel" to timeLabel,
            "createdAt" to now
        )
        runCatching {
            db.getReference(Nodes.MESSAGES).child(cKey).child(mKey).setValue(msg)
            if (toId.isNotBlank() && toId != fromId) {
                db.getReference(Nodes.DM_INBOX).child(safeKey(toId)).child(cKey).setValue(
                    mapOf(
                        "convId" to cKey,
                        "lastMsgId" to mKey,
                        "fromPlayerId" to safeKey(fromId),
                        "fromName" to fromName,
                        "text" to text,
                        "timeLabel" to timeLabel,
                        "createdAt" to now
                    )
                )
            }
        }.onSuccess { _lastSyncAt.value = now }.onFailure { _pendingQueue.value += 1 }
    }

    fun subscribeDmInbox(playerId: String, onInbox: (List<RemoteDmInboxItem>) -> Unit): () -> Unit {
        val db = database ?: return {}
        if (playerId.isBlank()) return {}
        val ref = db.getReference(Nodes.DM_INBOX).child(safeKey(playerId))
        runCatching { ref.keepSynced(true) }
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = snapshot.children.mapNotNull { child ->
                    val convId = child.readStr("convId").ifBlank { child.key ?: "" }
                    val fromId = child.readStr("fromPlayerId")
                    val text = child.readStr("text")
                    if (convId.isBlank() || fromId.isBlank() || text.isBlank()) return@mapNotNull null
                    RemoteDmInboxItem(
                        convId = convId,
                        lastMsgId = child.readStr("lastMsgId", "dm_${child.readLong("createdAt", 0L)}"),
                        fromPlayerId = fromId,
                        fromName = child.readStr("fromName", "Artiste"),
                        text = text,
                        timeLabel = child.readStr("timeLabel", "En ligne"),
                        createdAt = child.readLong("createdAt", System.currentTimeMillis())
                    )
                }.sortedByDescending { it.createdAt }
                onInbox(items)
            }

            override fun onCancelled(error: DatabaseError) = Unit
        }
        ref.addValueEventListener(listener)
        return { runCatching { ref.removeEventListener(listener) } }
    }

    fun subscribeMessages(convId: String, onMessages: (List<RemotePrivateMessage>) -> Unit): () -> Unit {
        val db = database ?: return {}
        if (convId.isBlank()) return {}
        val ref = db.getReference(Nodes.MESSAGES).child(safeKey(convId))
        runCatching { ref.keepSynced(true) }
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val msgs = snapshot.children.mapNotNull { child ->
                    val id = child.readStr("id").ifBlank { child.key ?: "" }
                    val text = child.readStr("text")
                    if (id.isBlank() || text.isBlank()) return@mapNotNull null
                    RemotePrivateMessage(
                        id = id,
                        fromPlayerId = child.readStr("fromPlayerId"),
                        toPlayerId = child.readStr("toPlayerId"),
                        fromName = child.readStr("fromName", "Artiste"),
                        text = text,
                        timeLabel = child.readStr("timeLabel", "En ligne"),
                        createdAt = child.readLong("createdAt", 0L)
                    )
                }.sortedBy { it.createdAt }.takeLast(100)
                onMessages(msgs)
            }

            override fun onCancelled(error: DatabaseError) = Unit
        }
        ref.addValueEventListener(listener)
        return { runCatching { ref.removeEventListener(listener) } }
    }

    fun publishSocialPost(
        playerId: String,
        postId: String,
        platform: String,
        authorName: String,
        text: String,
        hashtag: String,
        authorHandle: String = ""
    ) {
        val db = database ?: run { _pendingQueue.value += 1; return }
        val now = System.currentTimeMillis()
        val resolvedHandle = authorHandle.ifBlank {
            "@" + authorName.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "artiste" }
        }
        runCatching {
            db.getReference(Nodes.POSTS).child(safeKey(postId)).setValue(
                mapOf(
                    "id" to safeKey(postId),
                    "playerId" to safeKey(playerId),
                    "platform" to platform,
                    "authorName" to authorName.take(60),
                    "authorHandle" to resolvedHandle.take(40),
                    "text" to text.take(400),
                    "hashtag" to hashtag.take(50),
                    "likes" to 0,
                    "reposts" to 0,
                    "views" to 120,
                    "createdAt" to now
                )
            )
        }.onSuccess { _lastSyncAt.value = now }.onFailure { _pendingQueue.value += 1 }
    }

    fun publishFeaturingRequest(
        playerId: String,
        targetPlayerId: String,
        songTitle: String,
        fee: Long,
        reqId: String = "feat_${System.currentTimeMillis()}",
        fromArtistName: String = "",
        toArtistName: String = "",
        songId: String = "",
        revenueSplit: Int = 40,
        rightsSplit: Int = 40,
        versesCount: Int = 1,
        conditions: String = "Crédit officiel en featuring & validation commune.",
        conceptNote: String = "",
        trackMode: String = "future"
    ) {
        val db = database ?: run { _pendingQueue.value += 1; return }
        val key = safeKey(reqId)
        val now = System.currentTimeMillis()
        runCatching {
            db.getReference(Nodes.FEATURINGS).child(key).setValue(
                mapOf(
                    "id" to key,
                    "fromPlayerId" to safeKey(playerId),
                    "fromArtistName" to fromArtistName.take(60),
                    "toPlayerId" to safeKey(targetPlayerId),
                    "toArtistName" to toArtistName.take(60),
                    "songId" to songId,
                    "songTitle" to songTitle.take(80),
                    "fee" to fee,
                    "revenueSplit" to revenueSplit,
                    "rightsSplit" to rightsSplit,
                    "versesCount" to versesCount,
                    "conditions" to conditions.take(200),
                    "conceptNote" to conceptNote.take(200),
                    "trackMode" to trackMode,
                    "status" to "pending",
                    "createdAt" to now
                )
            )
        }.onSuccess { _lastSyncAt.value = now }.onFailure { _pendingQueue.value += 1 }
    }

    fun respondFeaturingRequest(
        featId: String,
        status: String,
        counterFee: Long? = null,
        counterRevenueSplit: Int? = null,
        counterRightsSplit: Int? = null,
        counterVersesCount: Int? = null
    ) {
        val db = database ?: return
        if (featId.isBlank()) return
        val key = safeKey(featId)
        val patch = mutableMapOf<String, Any?>(
            "status" to status,
            "respondedAt" to System.currentTimeMillis()
        )
        if (counterFee != null) patch["counterFee"] = counterFee
        if (counterRevenueSplit != null) patch["counterRevenueSplit"] = counterRevenueSplit
        if (counterRightsSplit != null) patch["counterRightsSplit"] = counterRightsSplit
        if (counterVersesCount != null) patch["counterVersesCount"] = counterVersesCount
        runCatching {
            db.getReference(Nodes.FEATURINGS).child(key).updateChildren(patch)
        }.onSuccess {
            _lastSyncAt.value = System.currentTimeMillis()
        }
    }

    fun subscribeFeaturings(onFeaturings: (List<RemoteFeaturingRecord>) -> Unit): () -> Unit {
        val db = database ?: return {}
        val ref = db.getReference(Nodes.FEATURINGS)
        runCatching { ref.keepSynced(true) }
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    val id = child.readStr("id").ifBlank { child.key ?: "" }
                    if (id.isBlank()) return@mapNotNull null
                    RemoteFeaturingRecord(
                        id = id,
                        fromPlayerId = child.readStr("fromPlayerId"),
                        fromArtistName = child.readStr("fromArtistName", "Artiste"),
                        toPlayerId = child.readStr("toPlayerId"),
                        toArtistName = child.readStr("toArtistName", "Artiste"),
                        songId = child.readStr("songId"),
                        songTitle = child.readStr("songTitle", "Nouveau Featuring"),
                        fee = child.readLong("fee", 1200L),
                        revenueSplit = child.readInt("revenueSplit", 40),
                        rightsSplit = child.readInt("rightsSplit", 40),
                        versesCount = child.readInt("versesCount", 1),
                        counterFee = child.readLong("counterFee", 0L),
                        counterRevenueSplit = child.readInt("counterRevenueSplit", 0),
                        counterRightsSplit = child.readInt("counterRightsSplit", 0),
                        counterVersesCount = child.readInt("counterVersesCount", 0),
                        conditions = child.readStr("conditions", "Crédit officiel en featuring & validation commune."),
                        conceptNote = child.readStr("conceptNote"),
                        trackMode = child.readStr("trackMode", "future"),
                        status = child.readStr("status", "pending"),
                        createdAt = child.readLong("createdAt", 0L)
                    )
                }.sortedByDescending { it.createdAt }
                onFeaturings(list)
            }

            override fun onCancelled(error: DatabaseError) = Unit
        }
        ref.addValueEventListener(listener)
        return { runCatching { ref.removeEventListener(listener) } }
    }

    fun syncLabel(labelId: String, ownerPlayerId: String, name: String, valuation: Long, level: Int) {
        val db = database ?: return
        if (labelId.isBlank() || ownerPlayerId.isBlank()) return
        val lKey = safeKey(labelId)
        val oKey = safeKey(ownerPlayerId)
        val payload = mapOf(
            "id" to lKey,
            "ownerPlayerId" to oKey,
            "name" to name.take(60),
            "valuation" to valuation.coerceAtLeast(0L),
            "level" to level.coerceAtLeast(1),
            "updatedAt" to System.currentTimeMillis()
        )
        runCatching {
            db.getReference(Nodes.LABELS).child(lKey).runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    val cur = currentData.value as? Map<*, *>
                    val existingOwner = cur?.get("ownerPlayerId")?.toString()
                    if (!existingOwner.isNullOrBlank() && existingOwner != oKey) {
                        return Transaction.abort()
                    }
                    currentData.value = payload
                    return Transaction.success(currentData)
                }

                override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) = Unit
            })
        }
    }

    fun submitLabelApplication(labelId: String, playerId: String, stageName: String, fans: Long) {
        val db = database ?: return
        runCatching {
            db.getReference(Nodes.LABEL_APPLICATIONS).child(safeKey(labelId)).child(safeKey(playerId)).setValue(
                mapOf(
                    "playerId" to safeKey(playerId),
                    "stageName" to stageName.take(60),
                    "fans" to fans,
                    "status" to "pending",
                    "createdAt" to System.currentTimeMillis()
                )
            )
        }
    }

    fun recordLabelPayout(labelId: String, payoutId: String, amount: Long, note: String) {
        val db = database ?: return
        runCatching {
            db.getReference(Nodes.LABEL_PAYOUTS).child(safeKey(labelId)).child(safeKey(payoutId)).setValue(
                mapOf(
                    "id" to safeKey(payoutId),
                    "amount" to amount,
                    "note" to note.take(120),
                    "createdAt" to System.currentTimeMillis()
                )
            )
        }
    }

    fun publishBeef(beefId: String, fromPlayerId: String, targetName: String, statement: String) {
        val db = database ?: return
        runCatching {
            db.getReference(Nodes.BEEFS).child(safeKey(beefId)).setValue(
                mapOf(
                    "id" to safeKey(beefId),
                    "fromPlayerId" to safeKey(fromPlayerId),
                    "targetName" to targetName.take(60),
                    "statement" to statement.take(280),
                    "createdAt" to System.currentTimeMillis()
                )
            )
        }
    }

    fun syncAwardWin(awardId: String, playerId: String, ceremonyName: String, categoryName: String, year: Int) {
        val db = database ?: return
        runCatching {
            db.getReference(Nodes.AWARDS).child(safeKey(awardId)).setValue(
                mapOf(
                    "id" to safeKey(awardId),
                    "playerId" to safeKey(playerId),
                    "ceremonyName" to ceremonyName.take(80),
                    "categoryName" to categoryName.take(80),
                    "year" to year,
                    "createdAt" to System.currentTimeMillis()
                )
            )
        }
    }

    fun syncArtistFollow(followerId: String, targetHandle: String, isFollowing: Boolean) {
        val db = database ?: return
        val targetKey = safeKey(targetHandle)
        runCatching {
            val ref = db.getReference(Nodes.ARTIST_FOLLOWS).child(safeKey(followerId)).child(targetKey)
            if (isFollowing) ref.setValue(true) else ref.removeValue()
        }
    }

    fun syncSoundTrend(soundId: String, title: String, uses: Int, category: String) {
        val db = database ?: return
        runCatching {
            db.getReference(Nodes.SOUND_TRENDS).child(safeKey(soundId)).setValue(
                mapOf(
                    "id" to safeKey(soundId),
                    "title" to title.take(80),
                    "uses" to uses,
                    "category" to category.take(30),
                    "updatedAt" to System.currentTimeMillis()
                )
            )
        }
    }

    fun syncStageDesign(playerId: String, projectId: String, design: StageDesignState) {
        val db = database ?: run {
            _pendingQueue.value += 1
            return
        }
        if (playerId.isBlank()) return
        val pKey = safeKey(playerId)
        val sKey = safeKey(projectId.ifBlank { "active_stage" })
        val now = System.currentTimeMillis()
        val payload = mapOf(
            "id" to sKey,
            "playerId" to pKey,
            "name" to design.name.take(60),
            "templateId" to design.templateId,
            "paletteId" to design.paletteId,
            "lightingPresetId" to design.lightingPresetId,
            "showroomEnvId" to design.showroomEnvId,
            "beamMode" to design.beamMode,
            "elementsCount" to design.elements.size,
            "updatedAt" to now
        )
        runCatching {
            db.getReference(Nodes.STAGE_DESIGNS).child(pKey).child(sKey).setValue(payload)
        }.onSuccess {
            if (_isFirebaseConnected.value) _lastSyncAt.value = now
        }.onFailure {
            _pendingQueue.value += 1
        }
    }

    fun syncCareerEcosystemSnapshot(
        playerId: String,
        merchDropsCount: Int,
        merchRevenue: Long,
        luxuryAssetsCount: Int,
        luxuryPortfolioValue: Long,
        lifestyleTier: String,
        agencyStaffCount: Int,
        monthlyAgencyPayroll: Long
    ) {
        val db = database ?: return
        if (playerId.isBlank()) return
        val pKey = safeKey(playerId)
        val now = System.currentTimeMillis()
        val payload = mapOf(
            "playerId" to pKey,
            "merchDropsCount" to merchDropsCount.coerceAtLeast(0),
            "merchRevenue" to merchRevenue.coerceAtLeast(0L),
            "luxuryAssetsCount" to luxuryAssetsCount.coerceAtLeast(0),
            "luxuryPortfolioValue" to luxuryPortfolioValue.coerceAtLeast(0L),
            "lifestyleTier" to lifestyleTier.take(40),
            "agencyStaffCount" to agencyStaffCount.coerceAtLeast(0),
            "monthlyAgencyPayroll" to monthlyAgencyPayroll.coerceAtLeast(0L),
            "updatedAt" to now
        )
        runCatching {
            db.getReference(Nodes.EMPIRE_SYNC).child(pKey).setValue(payload)
        }.onSuccess {
            if (_isFirebaseConnected.value) _lastSyncAt.value = now
        }.onFailure {
            _pendingQueue.value += 1
        }
    }

    fun flushPendingCounter() {
        if (_isFirebaseConnected.value) {
            _pendingQueue.value = 0
            _lastSyncAt.value = System.currentTimeMillis()
        }
    }
}
