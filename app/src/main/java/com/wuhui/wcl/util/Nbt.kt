package com.wuhui.wcl.util

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.InputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * 最小 NBT 读写（从零实现），仅用于 Minecraft 的 servers.dat。
 * servers.dat 结构：gzip( compound { list "servers" of compound {
 *   string name, string ip, byte acceptTextures } } )
 */
object Nbt {

    private const val TAG_END = 0
    private const val TAG_BYTE = 1
    private const val TAG_SHORT = 2
    private const val TAG_INT = 3
    private const val TAG_LONG = 4
    private const val TAG_FLOAT = 5
    private const val TAG_DOUBLE = 6
    private const val TAG_BYTE_ARRAY = 7
    private const val TAG_STRING = 8
    private const val TAG_LIST = 9
    private const val TAG_COMPOUND = 10
    private const val TAG_INT_ARRAY = 11
    private const val TAG_LONG_ARRAY = 12

    data class Server(val name: String, val ip: String, val acceptTextures: Boolean = false)

    /** 读取 servers.dat，兼容 gzip 与未压缩两种格式。 */
    fun readServers(file: File): List<Server> {
        if (!file.exists() || file.length() == 0L) return emptyList()
        val fromGzip = runCatching { GZIPInputStream(file.inputStream()).use { readFrom(it) } }
            .getOrNull()
        if (!fromGzip.isNullOrEmpty()) return fromGzip
        return runCatching { file.inputStream().use { readFrom(it) } }.getOrDefault(emptyList())
    }

    private fun readFrom(input: InputStream): List<Server> {
        val dis = DataInputStream(input)
        if (dis.readUnsignedByte() != TAG_COMPOUND) return emptyList()
        dis.readNbtString() // root name
        val result = mutableListOf<Server>()
        while (true) {
            val type = dis.readUnsignedByte()
            if (type == TAG_END) break
            val name = dis.readNbtString()
            if (type == TAG_LIST && name == "servers") {
                val itemType = dis.readUnsignedByte()
                val count = dis.readInt()
                for (i in 0 until count) {
                    if (itemType == TAG_COMPOUND) {
                        result.add(readServer(dis))
                    } else {
                        skip(dis, itemType)
                    }
                }
            } else {
                skip(dis, type)
            }
        }
        return result
    }

    private fun readServer(dis: DataInputStream): Server {
        var name = ""
        var ip = ""
        var accept = false
        while (true) {
            val type = dis.readUnsignedByte()
            if (type == TAG_END) break
            val key = dis.readNbtString()
            when (type) {
                TAG_STRING -> {
                    val value = dis.readNbtString()
                    if (key == "name") name = value
                    if (key == "ip") ip = value
                }
                TAG_BYTE -> {
                    if (key == "acceptTextures") accept = dis.readByte().toInt() != 0
                    else dis.readByte()
                }
                else -> skip(dis, type)
            }
        }
        return Server(name, ip, accept)
    }

    /** 写入 servers.dat（gzip 压缩，Minecraft 标准格式）。 */
    fun writeServers(file: File, servers: List<Server>) {
        file.parentFile?.mkdirs()
        val baos = ByteArrayOutputStream()
        val dos = DataOutputStream(baos)
        dos.writeByte(TAG_COMPOUND)
        dos.writeNbtString("") // root name
        dos.writeByte(TAG_LIST)
        dos.writeNbtString("servers")
        dos.writeByte(TAG_COMPOUND) // list item type
        dos.writeInt(servers.size)
        for (s in servers) {
            dos.writeByte(TAG_STRING); dos.writeNbtString("name"); dos.writeNbtString(s.name)
            dos.writeByte(TAG_STRING); dos.writeNbtString("ip"); dos.writeNbtString(s.ip)
            dos.writeByte(TAG_BYTE); dos.writeNbtString("acceptTextures")
            dos.writeByte(if (s.acceptTextures) 1 else 0)
            dos.writeByte(TAG_END) // end server compound
        }
        dos.writeByte(TAG_END) // end root compound
        dos.flush()
        GZIPOutputStream(file.outputStream()).use { it.write(baos.toByteArray()) }
    }

    private fun skip(dis: DataInputStream, type: Int) {
        when (type) {
            TAG_BYTE -> dis.readByte()
            TAG_SHORT -> dis.readShort()
            TAG_INT -> dis.readInt()
            TAG_LONG -> dis.readLong()
            TAG_FLOAT -> dis.readFloat()
            TAG_DOUBLE -> dis.readDouble()
            TAG_BYTE_ARRAY -> discard(dis, dis.readInt())
            TAG_STRING -> discard(dis, dis.readUnsignedShort())
            TAG_LIST -> {
                val itemType = dis.readUnsignedByte()
                val count = dis.readInt()
                repeat(count) { skip(dis, itemType) }
            }
            TAG_COMPOUND -> {
                while (true) {
                    val t = dis.readUnsignedByte()
                    if (t == TAG_END) break
                    discard(dis, dis.readUnsignedShort())
                    skip(dis, t)
                }
            }
            TAG_INT_ARRAY -> discard(dis, dis.readInt() * 4)
            TAG_LONG_ARRAY -> discard(dis, dis.readInt() * 8)
        }
    }

    private fun discard(dis: DataInputStream, count: Int) {
        var remaining = count
        val buffer = ByteArray(8192)
        while (remaining > 0) {
            val read = dis.read(buffer, 0, minOf(remaining, buffer.size))
            if (read < 0) break
            remaining -= read
        }
    }

    private fun DataInputStream.readNbtString(): String {
        val len = readUnsignedShort()
        val bytes = ByteArray(len)
        readFully(bytes)
        return String(bytes, Charsets.UTF_8)
    }

    private fun DataOutputStream.writeNbtString(s: String) {
        val bytes = s.toByteArray(Charsets.UTF_8)
        writeShort(bytes.size)
        write(bytes)
    }
}
