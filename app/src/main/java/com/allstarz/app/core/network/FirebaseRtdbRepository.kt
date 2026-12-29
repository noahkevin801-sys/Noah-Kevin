package com.allstarz.app.core.network

import com.allstarz.app.core.data.OnlinePlayerCacheEntity
import com.allstarz.app.core.model.ArtistState
import com.allstarz.app.core.model.DramaEvent
import com.google.firebase.FirebaseApp
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Native Android Firebase Realtime Database client for the EXISTING `all-starz-online` project
 * (exact 13 nodes matching `index.html`).
 * Strictly offline-safe: if `google-services.json` is not yet placed in `app/` or device is offline,
 * all operations degrade silently without crashing.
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
    }

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private var database: FirebaseDatabase? = null
    private var initialized = false

    private fun safeKey(raw: String): String =
        raw.ifBlank { "unknown" }.replace(Regex("[.#$\\[\\]/]"), "_")

    fun initializeIfAvailable() {
        if (initialized) return
        initialized = true
        runCatching {
            if (FirebaseApp.getApps(FirebaseApp.getInstance().applicationContext).isEmpty()) return
            val db = FirebaseDatabase.getInstance(DATABASE_URL)
            runCatching { db.setPersistenceEnabled(true) }
            database = db

            db.getReference(".info/connected").addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    _isConnected.value = snapshot.getValue(Boolean::class.java) == true
                }

                override fun onCancelled(error: DatabaseError) {
                    _isConnected.value = false
                }
            })
        }.onFailure {
            database = null
            _isConnected.value = false
        }
    }

    fun isReady(): Boolean = database != null

    fun syncPlayer(playerId: String, artist: ArtistState) {
        val db = database ?: return
        if (playerId.isBlank()) return
        val key = safeKey(playerId)
        val payload = mapOf(
            "playerId" to key,
            "stageName" to artist.stageName,
            "genre" to artist.genreId,
            "avatarUrl" to artist.avatarUrl,
            "fans" to artist.fans,
            "monthlyListeners" to artist.monthlyListeners,
            "totalStreams" to artist.totalStreams,
            "fame" to artist.fame,
            "reputation" to artist.reputation,
            "concertsPlayed" to artist.concertsPlayed,
            "updatedAt" to System.currentTimeMillis()
        )
        runCatching {
            db.getReference(Nodes.PLAYERS).child(key).setValue(payload)
        }
    }

    fun subscribePlayers(onPlayers: (List<OnlinePlayerCacheEntity>) -> Unit): () -> Unit {
        val db = database ?: return {}
        val ref = db.getReference(Nodes.PLAYERS)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    val id = child.child("playerId").getValue(String::class.java) ?: child.key ?: return@mapNotNull null
                    val name = child.child("stageName").getValue(String::class.java) ?: return@mapNotNull null
                    OnlinePlayerCacheEntity(
                        playerId = id,
                        stageName = name,
                        genre = child.child("genre").getValue(String::class.java) ?: "pop",
                        avatarUrl = child.child("avatarUrl").getValue(String::class.java) ?: "",
                        fans = child.child("fans").getValue(Long::class.java) ?: 0L,
                        monthlyListeners = child.child("monthlyListeners").getValue(Long::class.java) ?: 0L,
                        totalStreams = child.child("totalStreams").getValue(Long::class.java) ?: 0L,
                        fame = (child.child("fame").getValue(Long::class.java) ?: 0L).toInt(),
                        reputation = (child.child("reputation").getValue(Long::class.java) ?: 50L).toInt(),
                        updatedAt = child.child("updatedAt").getValue(Long::class.java) ?: System.currentTimeMillis()
                    )
                }
                onPlayers(list)
            }

            override fun onCancelled(error: DatabaseError) = Unit
        }
        ref.addValueEventListener(listener)
        return { runCatching { ref.removeEventListener(listener) } }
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

    fun sendPrivateMessage(convId: String, msgId: String, fromId: String, toId: String, fromName: String, text: String) {
        val db = database ?: return
        val cKey = safeKey(convId)
        val mKey = safeKey(msgId)
        val now = System.currentTimeMillis()
        val msg = mapOf(
            "id" to mKey,
            "fromPlayerId" to safeKey(fromId),
            "toPlayerId" to safeKey(toId),
            "fromName" to fromName,
            "text" to text,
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
                        "createdAt" to now
                    )
                )
            }
        }
    }
}
