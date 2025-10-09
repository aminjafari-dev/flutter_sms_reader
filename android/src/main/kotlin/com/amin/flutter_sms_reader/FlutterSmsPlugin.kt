package com.amin.flutter_sms_reader

import android.app.Activity
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.Telephony
import androidx.annotation.NonNull
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.embedding.engine.plugins.activity.ActivityAware
import io.flutter.embedding.engine.plugins.activity.ActivityPluginBinding
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.common.MethodChannel.MethodCallHandler
import io.flutter.plugin.common.MethodChannel.Result


class FlutterSmsPlugin: FlutterPlugin, MethodCallHandler, ActivityAware {
  private lateinit var mChannel: MethodChannel
  private var activity: Activity? = null

  override fun onAttachedToActivity(binding: ActivityPluginBinding) {
    activity = binding.activity
  }

  override fun onDetachedFromActivity() {
    activity = null
  }

  override fun onDetachedFromActivityForConfigChanges() {
    activity = null
  }

  override fun onReattachedToActivityForConfigChanges(binding: ActivityPluginBinding) {
    activity = binding.activity
  }

  override fun onAttachedToEngine(@NonNull flutterPluginBinding: FlutterPlugin.FlutterPluginBinding) {
    setupCallbackChannels(flutterPluginBinding.binaryMessenger)
  }

  override fun onDetachedFromEngine(@NonNull binding: FlutterPlugin.FlutterPluginBinding) {
    teardown()
  }

  private fun setupCallbackChannels(messenger: BinaryMessenger) {
    mChannel = MethodChannel(messenger, "flutter_sms")
    mChannel.setMethodCallHandler(this)
  }

  private fun teardown() {
    mChannel.setMethodCallHandler(null)
  }


  override fun onMethodCall(call: MethodCall, result: Result) {
    when (call.method) {
        "getAllSms" -> getAllSms(result)
        "getConversations" -> {
          val limit = (call.argument<Int>("limit") ?: 0)
          val offset = (call.argument<Int>("offset") ?: 0)
          getConversations(limit, offset, result)
        }
        "getConversationMessages" -> {
          val threadId = call.argument<String>("threadId")
          if (threadId.isNullOrEmpty()) {
            result.error("INVALID_THREAD_ID", "Thread ID cannot be null or empty", null)
          } else {
            getConversationMessages(threadId, result)
          }
        }
        "getMessagesByAddress" -> {
          val address = call.argument<String>("address")
          if (address.isNullOrEmpty()) {
            result.error("INVALID_ADDRESS", "Address cannot be null or empty", null)
          } else {
            getMessagesByAddress(address, result)
          }
        }
        else -> result.notImplemented()
    }
  }


  private fun getAllSms(result: Result) {
    try {
      val messages = mutableListOf<Map<String, Any?>>()
      val uri: Uri = Telephony.Sms.CONTENT_URI
      val projection = arrayOf(
        Telephony.Sms._ID,
        Telephony.Sms.ADDRESS,
        Telephony.Sms.BODY,
        Telephony.Sms.DATE,
        Telephony.Sms.DATE_SENT,
        Telephony.Sms.TYPE,
        Telephony.Sms.READ
      )
      val sortOrder = Telephony.Sms.DATE + " DESC"
      val cursor: Cursor? = activity?.contentResolver?.query(uri, projection, null, null, sortOrder)
      cursor?.use { c ->
        while (c.moveToNext()) {
          val map = hashMapOf<String, Any?>(
            "id" to c.getString(c.getColumnIndexOrThrow(Telephony.Sms._ID)),
            "address" to c.getString(c.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)),
            "body" to c.getString(c.getColumnIndexOrThrow(Telephony.Sms.BODY)),
            "date" to c.getLong(c.getColumnIndexOrThrow(Telephony.Sms.DATE)),
            "dateSent" to c.getLong(c.getColumnIndexOrThrow(Telephony.Sms.DATE_SENT)),
            "type" to c.getInt(c.getColumnIndexOrThrow(Telephony.Sms.TYPE)),
            "read" to c.getInt(c.getColumnIndexOrThrow(Telephony.Sms.READ))
          )
          messages.add(map)
        }
      }
      result.success(messages)
    } catch (e: Exception) {
      result.error("SMS_READ_ERROR", "Error reading SMS messages: ${e.message}", null)
    }
  }

  private fun getConversations(limit: Int, offset: Int, result: Result) {
    try {
      val conversationsUri = Uri.parse("content://mms-sms/conversations")
      val projection = arrayOf("_id", "thread_id", "date", "snippet")
      var sortOrder = "date DESC"
      if (limit > 0) {
        sortOrder += " LIMIT $limit"
        if (offset > 0) sortOrder += " OFFSET $offset"
      }
      val cursor = activity?.contentResolver?.query(conversationsUri, projection, null, null, sortOrder)
      val list = mutableListOf<Map<String, Any?>>()
      cursor?.use { conv ->
        while (conv.moveToNext()) {
          val threadId = conv.getLong(conv.getColumnIndexOrThrow("thread_id"))
          val date = conv.getLong(conv.getColumnIndexOrThrow("date"))
          val smsCursor = activity?.contentResolver?.query(
            Telephony.Sms.CONTENT_URI,
            arrayOf("address", "body", "date"),
            "thread_id = ?",
            arrayOf(threadId.toString()),
            "date DESC LIMIT 1"
          )
          var address = ""
          var latestBody = ""
          smsCursor?.use { sc ->
            if (sc.moveToFirst()) {
              address = sc.getString(sc.getColumnIndexOrThrow("address")) ?: ""
              latestBody = sc.getString(sc.getColumnIndexOrThrow("body")) ?: ""
            }
          }
          val item = hashMapOf<String, Any?>(
            "_id" to conv.getLong(conv.getColumnIndexOrThrow("_id")),
            "thread_id" to threadId,
            "address" to address,
            "date" to date,
            "snippet" to latestBody
          )
          list.add(item)
        }
      }
      result.success(list)
    } catch (e: Exception) {
      result.error("PHONE_NUMBER_READ_ERROR", "Error reading phone numbers: ${e.message}", null)
    }
  }

  private fun getConversationMessages(threadId: String, result: Result) {
    try {
      val projection = arrayOf(
        Telephony.Sms._ID,
        Telephony.Sms.ADDRESS,
        Telephony.Sms.BODY,
        Telephony.Sms.DATE,
        Telephony.Sms.DATE_SENT,
        Telephony.Sms.TYPE,
        Telephony.Sms.READ,
        Telephony.Sms.THREAD_ID
      )
      val cursor = activity?.contentResolver?.query(
        Telephony.Sms.CONTENT_URI,
        projection,
        Telephony.Sms.THREAD_ID + " = ?",
        arrayOf(threadId),
        Telephony.Sms.DATE + " ASC"
      )
      val list = mutableListOf<Map<String, Any?>>()
      cursor?.use { c ->
        while (c.moveToNext()) {
          val map = hashMapOf<String, Any?>(
            "id" to c.getString(c.getColumnIndexOrThrow(Telephony.Sms._ID)),
            "address" to c.getString(c.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)),
            "body" to c.getString(c.getColumnIndexOrThrow(Telephony.Sms.BODY)),
            "date" to c.getLong(c.getColumnIndexOrThrow(Telephony.Sms.DATE)),
            "dateSent" to c.getLong(c.getColumnIndexOrThrow(Telephony.Sms.DATE_SENT)),
            "type" to c.getInt(c.getColumnIndexOrThrow(Telephony.Sms.TYPE)),
            "read" to c.getInt(c.getColumnIndexOrThrow(Telephony.Sms.READ)),
            "threadId" to c.getLong(c.getColumnIndexOrThrow(Telephony.Sms.THREAD_ID))
          )
          list.add(map)
        }
      }
      result.success(list)
    } catch (e: Exception) {
      result.error("CONVERSATION_MESSAGES_ERROR", "Error reading conversation messages: ${e.message}", null)
    }
  }

  private fun getMessagesByAddress(address: String, result: Result) {
    try {
      val projection = arrayOf(
        Telephony.Sms._ID,
        Telephony.Sms.ADDRESS,
        Telephony.Sms.BODY,
        Telephony.Sms.DATE,
        Telephony.Sms.DATE_SENT,
        Telephony.Sms.TYPE,
        Telephony.Sms.READ
      )
      val cursor = activity?.contentResolver?.query(
        Telephony.Sms.CONTENT_URI,
        projection,
        Telephony.Sms.ADDRESS + " = ?",
        arrayOf(address),
        Telephony.Sms.DATE + " ASC"
      )
      val list = mutableListOf<Map<String, Any?>>()
      cursor?.use { c ->
        while (c.moveToNext()) {
          val map = hashMapOf<String, Any?>(
            "id" to c.getString(c.getColumnIndexOrThrow(Telephony.Sms._ID)),
            "address" to c.getString(c.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)),
            "body" to c.getString(c.getColumnIndexOrThrow(Telephony.Sms.BODY)),
            "date" to c.getLong(c.getColumnIndexOrThrow(Telephony.Sms.DATE)),
            "dateSent" to c.getLong(c.getColumnIndexOrThrow(Telephony.Sms.DATE_SENT)),
            "type" to c.getInt(c.getColumnIndexOrThrow(Telephony.Sms.TYPE)),
            "read" to c.getInt(c.getColumnIndexOrThrow(Telephony.Sms.READ))
          )
          list.add(map)
        }
      }
      result.success(list)
    } catch (e: Exception) {
      result.error("CONVERSATION_MESSAGES_ERROR", "Error reading conversation messages: ${e.message}", null)
    }
  }
}