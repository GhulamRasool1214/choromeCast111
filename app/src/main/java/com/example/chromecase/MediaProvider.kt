package com.example.chromecase

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import org.json.JSONArray
import org.json.JSONObject

object MediaProvider {
    
    private val mediaCache = mutableMapOf<String, MediaItem>()
    
    fun getMediaFiles(context: Context, type: String = "all"): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        
        when (type) {
            "images" -> items.addAll(getImages(context))
            "videos" -> items.addAll(getVideos(context))
            "audios" -> items.addAll(getAudios(context))
            else -> {
                items.addAll(getImages(context))
                items.addAll(getVideos(context))
                items.addAll(getAudios(context))
            }
        }
        
        // Cache media items for quick lookup
        items.forEach { mediaCache[it.id.toString()] = it }
        
        return items
    }
    
    fun getMediaFileByName(context: Context, fileName: String): MediaItem? {
        return mediaCache[fileName] ?: findMediaById(context, fileName)
    }
    
    private fun findMediaById(context: Context, id: String): MediaItem? {
        val allMedia = getMediaFiles(context)
        return allMedia.find { it.id.toString() == id }
    }
    
    private fun getImages(context: Context): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATA,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.SIZE
        )
        
        val cursor: Cursor? = context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )
        
        cursor?.use {
            val idColumn = it.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameColumn = it.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val dataColumn = it.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
            val mimeColumn = it.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
            val sizeColumn = it.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            
            while (it.moveToNext()) {
                val id = it.getLong(idColumn)
                val name = it.getString(nameColumn)
                val data = it.getString(dataColumn)
                val mimeType = it.getString(mimeColumn)
                val size = it.getLong(sizeColumn)
                
                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id
                )
                
                items.add(MediaItem(
                    id = id,
                    name = name,
                    uri = contentUri,
                    path = data,
                    mimeType = mimeType,
                    type = "image",
                    size = size
                ))
            }
        }
        
        return items
    }
    
    private fun getVideos(context: Context): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE
        )
        
        val cursor: Cursor? = context.contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            "${MediaStore.Video.Media.DATE_ADDED} DESC"
        )
        
        cursor?.use {
            val idColumn = it.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameColumn = it.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val dataColumn = it.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
            val mimeColumn = it.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
            val durationColumn = it.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val sizeColumn = it.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            
            while (it.moveToNext()) {
                val id = it.getLong(idColumn)
                val name = it.getString(nameColumn)
                val data = it.getString(dataColumn)
                val mimeType = it.getString(mimeColumn)
                val duration = it.getLong(durationColumn)
                val size = it.getLong(sizeColumn)
                
                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id
                )
                
                items.add(MediaItem(
                    id = id,
                    name = name,
                    uri = contentUri,
                    path = data,
                    mimeType = mimeType,
                    type = "video",
                    duration = duration,
                    size = size
                ))
            }
        }
        
        return items
    }
    
    private fun getAudios(context: Context): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.SIZE
        )
        
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        
        val cursor: Cursor? = context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            "${MediaStore.Audio.Media.DATE_ADDED} DESC"
        )
        
        cursor?.use {
            val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val nameColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val dataColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val mimeColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val durationColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val artistColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val sizeColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            
            while (it.moveToNext()) {
                val id = it.getLong(idColumn)
                val name = it.getString(nameColumn)
                val data = it.getString(dataColumn)
                val mimeType = it.getString(mimeColumn)
                val duration = it.getLong(durationColumn)
                val artist = it.getString(artistColumn)
                val size = it.getLong(sizeColumn)
                
                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id
                )
                
                items.add(MediaItem(
                    id = id,
                    name = name,
                    uri = contentUri,
                    path = data,
                    mimeType = mimeType,
                    type = "audio",
                    duration = duration,
                    artist = artist,
                    size = size
                ))
            }
        }
        
        return items
    }
    
    fun List<MediaItem>.toJson(): String {
        val jsonArray = JSONArray()
        
        this.forEach { item ->
            val jsonObject = JSONObject().apply {
                put("id", item.id)
                put("name", item.name)
                put("mimeType", item.mimeType)
                put("type", item.type)
                put("duration", item.duration)
                put("artist", item.artist ?: "")
                put("size", item.size)
            }
            jsonArray.put(jsonObject)
        }
        
        return jsonArray.toString()
    }
}

data class MediaItem(
    val id: Long,
    val name: String,
    val uri: Uri,
    val path: String,
    val mimeType: String,
    val type: String,
    val duration: Long = 0,
    val artist: String? = null,
    val size: Long = 0
)