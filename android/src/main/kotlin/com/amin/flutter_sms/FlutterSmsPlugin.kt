package com.amin.flutter_sms_reader

import android.annotation.TargetApi
import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import android.util.Log
import androidx.annotation.NonNull
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.embedding.engine.plugins.activity.ActivityAware
import io.flutter.embedding.engine.plugins.activity.ActivityPluginBinding
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.common.MethodChannel.MethodCallHandler
import io.flutter.plugin.common.MethodChannel.Result
import io.flutter.plugin.common.PluginRegistry.Registrar


class FlutterSmsPlugin: FlutterPlugin, MethodCallHandler, ActivityAware {
  private lateinit var mChannel: MethodChannel
  private var activity: Activity? = null
  private val REQUEST_CODE_SEND_SMS = 205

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

  // V1 embedding entry point. This is deprecated and will be removed in a future Flutter
  // release but we leave it here in case someone's app does not utilize the V2 embedding yet.
  companion object {
    @JvmStatic
    fun registerWith(registrar: Registrar) {
      val inst = FlutterSmsPlugin()
      inst.activity = registrar.activity()
      inst.setupCallbackChannels(registrar.messenger())
    }
  }

  override fun onMethodCall(call: MethodCall, result: Result) {
    when (call.method) {
        "sendSMS" -> {
          if (!canSendSMS()) {
            result.error(
                    "device_not_capable",
                    "The current device is not capable of sending text messages.",
                    "A device may be unable to send messages if it does not support messaging or if it is not currently configured to send messages. This only applies to the ability to send text messages via iMessage, SMS, and MMS.")
            return
          }
          val message = call.argument<String?>("message") ?: ""
          val recipients = call.argument<String?>("recipients") ?: ""
          val sendDirect = call.argument<Boolean?>("sendDirect") ?: false
          sendSMS(result, recipients, message!!, sendDirect)
        }
        "canSendSMS" -> result.success(canSendSMS())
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

  @TargetApi(Build.VERSION_CODES.ECLAIR)
  private fun canSendSMS(): Boolean {
    if (!activity!!.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY))
      return false
    val intent = Intent(Intent.ACTION_SENDTO)
    intent.data = Uri.parse("smsto:")
    val activityInfo = intent.resolveActivityInfo(activity!!.packageManager, intent.flags.toInt())
    return !(activityInfo == null || !activityInfo.exported)
  }

  private fun sendSMS(result: Result, phones: String, message: String, sendDirect: Boolean) {
    if (sendDirect) {
      sendSMSDirect(result, phones, message);
    }
    else {
      sendSMSDialog(result, phones, message);
    }
  }

  private fun sendSMSDirect(result: Result, phones: String, message: String) {
    // SmsManager is android.telephony
    val sentIntent = PendingIntent.getBroadcast(activity, 0, Intent("SMS_SENT_ACTION"), PendingIntent.FLAG_IMMUTABLE)
    val mSmsManager = SmsManager.getDefault()
    val numbers = phones.split(";")

    for (num in numbers) {
      Log.d("Flutter SMS", "msg.length() : " + message.toByteArray().size)
      if (message.toByteArray().size > 80) {
        val partMessage = mSmsManager.divideMessage(message)
        mSmsManager.sendMultipartTextMessage(num, null, partMessage, null, null)
      } else {
        mSmsManager.sendTextMessage(num, null, message, sentIntent, null)
      }
    }

    result.success("SMS Sent!")
  }

  private fun sendSMSDialog(result: Result, phones: String, message: String) {
    val intent = Intent(Intent.ACTION_SENDTO)
    intent.data = Uri.parse("smsto:$phones")
    intent.putExtra("sms_body", message)
    intent.putExtra(Intent.EXTRA_TEXT, message)
    activity?.startActivityForResult(intent, REQUEST_CODE_SEND_SMS)
    result.success("SMS Sent!")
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