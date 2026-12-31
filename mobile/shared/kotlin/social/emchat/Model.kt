package social.emchat

import kotlinx.serialization.Serializable

/** What the server sends. Names match app/src/Controllers/ApiController.php. */

@Serializable
data class Person(
    val id: Long = 0,
    val username: String = "",
    val name: String = "",
    val avatar: String = "",
    val bio: String = "",
    val follow: String = "none",
    val self: Boolean = false,
    val admin: Boolean = false,
)

@Serializable
data class Limits(val post_images: Int = 4, val message_files: Int = 6, val edit_seconds: Long = 5400)

@Serializable
data class Profile(
    val id: Long = 0,
    val username: String = "",
    val name: String = "",
    val avatar: String = "",
    val bio: String = "",
    val location: String = "",
    val website: String = "",
    val joined: Long = 0,
    val private: Boolean = false,
    val followers: Int = 0,
    val following: Int = 0,
    val posts: Int = 0,
    val self: Boolean = false,
    val follow: String = "none",
    val follows_you: Boolean = false,
    val blocked: Boolean = false,
    val blocks_you: Boolean = false,
    val muted: Boolean = false,
    val lists: Boolean = false,
    // only for the signed-in member
    val email: String = "",
    val discoverable: Boolean = true,
    val e2e: Boolean = false,
    /** This member has to keep a backup PIN: it can be changed, but not removed. */
    val pin_required: Boolean = false,
    /** Nothing else opens until the PIN is chosen. */
    val needs_pin: Boolean = false,
    val limits: Limits = Limits(),
) {
    val person get() = Person(id, username, name, avatar)
}

@Serializable
data class Media(val url: String, val w: Int = 0, val h: Int = 0, val alt: String = "")

@Serializable
data class Post(
    val id: Long,
    val user: Person,
    val body: String = "",
    val visibility: String = "public",
    val reply_to: Long? = null,
    val likes: Int = 0,
    val replies: Int = 0,
    val liked: Boolean = false,
    val at: Long = 0,
    val edited: Boolean = false,
    /** At the top of its author's profile. Null: this server can't pin posts yet. */
    val pinned: Boolean? = null,
    val media: List<Media> = emptyList(),
    /** In a discussion: the comment this reply is listed below, and who it is meant for if that is someone else. */
    val under: Long? = null,
    val answers: String? = null,
)

@Serializable
data class Alert(
    val id: Long,
    val type: String,
    val user: Person,
    val subject: Long? = null,
    val text: String = "",
    val at: Long = 0,
    val unread: Boolean = false,
    /** The first photo of the post it is about. */
    val photo: String = "",
    /** For new followers: whether this member follows them back. Null: this server doesn't say. */
    val follow: String? = null,
)

@Serializable
data class LastMessage(val sender: Long, val name: String = "", val kind: String = "text", val body: String = "")

@Serializable
data class Chat(
    val id: Long,
    val group: Boolean = false,
    val title: String = "",
    val photo: String = "",
    val other: Person? = null,
    val members: Int = 0,
    val at: Long = 0,
    val unread: Int = 0,
    val last: LastMessage? = null,
)

@Serializable
data class ChatInfo(
    val id: Long,
    val group: Boolean = false,
    val title: String = "",
    val photo: String = "",
    val other: Person? = null,
    val request: Boolean = false,
    val admin: Boolean = false,
    val block: String = "",
    val members: List<Person> = emptyList(),
)

@Serializable
data class Attachment(
    val kind: String = "file",
    val url: String,
    val name: String = "",
    val mime: String = "",
    val size: Long = 0,
    val w: Int = 0,
    val h: Int = 0,
)

@Serializable
data class Quote(val id: Long, val sender: Long = 0, val name: String = "", val body: String = "", val deleted: Boolean = false)

@Serializable
data class Message(
    val id: Long,
    val sender: Person,
    val kind: String = "text",
    val body: String = "",
    val at: Long = 0,
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val reply: Quote? = null,
    val files: List<Attachment> = emptyList(),
)

@Serializable
data class PublicKeyInfo(val id: Long = 0, val user_id: Long = 0, val public_key: String)

@Serializable
data class ChatMember(val user_id: Long, val username: String = "", val key: PublicKeyInfo? = null)

@Serializable
data class LockedBackup(val keyring: String, val salt: String, val iterations: Int)

/** A browser or phone that is signed in to this account. The texts come from the server in the member's language. */
@Serializable
data class SignedIn(val id: String, val name: String = "", val last: String = "", val login: String = "", val phone: Boolean = false, val here: Boolean = false)

/** One shape for every answer; each call only fills the parts it is about. */
@Serializable
data class Answer(
    val ok: Boolean = false,
    val error: String? = null,
    val auth: Boolean = true,
    val id: Long = 0,
    val request: String = "",
    val token: String = "",
    val signup: String = "",
    val email: String = "",
    val available: Boolean = false,
    val reason: String = "",
    val user: Profile? = null,
    val post: Post? = null,
    val parent: Post? = null,
    val posts: List<Post> = emptyList(),
    val replies: List<Post> = emptyList(),
    /** The whole discussion came along, not only the direct replies. */
    val thread: Boolean = false,
    val next: Long? = null,
    val people: List<Person> = emptyList(),
    val liked: Boolean = false,
    val count: Int = 0,
    val status: String = "",
    val chats: List<Chat> = emptyList(),
    val chat: ChatInfo? = null,
    val message: String = "",
    val now: Long = 0,
    val seen: Long = 0,
    val more: Boolean = false,
    val key: PublicKeyInfo? = null,
    val my_keys: List<Long> = emptyList(),
    val has_backup: Boolean = false,
    val key_id: Long = 0,
    val keys: Map<String, PublicKeyInfo> = emptyMap(),
    val members: List<ChatMember> = emptyList(),
    val backups: kotlinx.serialization.json.JsonElement? = null,
    val is_private: Boolean = false,
    val discoverable: Boolean = false,
    val blocked: List<Person> = emptyList(),
    val muted: List<Person> = emptyList(),
    val devices: List<SignedIn> = emptyList(),
)

@Serializable
data class ChatList(val chats: List<Chat> = emptyList(), val requests: List<Chat> = emptyList())

@Serializable
data class MessagePage(
    val now: Long = 0,
    val seen: Long = 0,
    val more: Boolean = false,
    val items: List<Message> = emptyList(),
    val revised: List<Message> = emptyList(),
)

@Serializable
data class AlertPage(val requests: List<Person> = emptyList(), val requests_total: Int = 0, val items: List<Alert> = emptyList())

@Serializable
data class Pulse(val notifications: Int = 0, val messages: Int = 0, val requests: Int = 0)
