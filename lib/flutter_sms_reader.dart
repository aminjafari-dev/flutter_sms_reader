import 'package:flutter/services.dart';

class FlutterSmsReader {
  static const MethodChannel _channel = MethodChannel('flutter_sms');

  /// Get all SMS messages
  /// Returns a list of SMS messages with id, address, body, date, dateSent, type, and read status
  static Future<List<Map<String, dynamic>>> getAllSms() async {
    try {
      // Platform channels often return List<Map<Object?, Object?>>.
      // Normalize each map to Map<String, dynamic> safely.
      final List<dynamic> result = await _channel.invokeMethod('getAllSms');
      return result
          .map(
            (e) => Map<String, dynamic>.from(
              (e as Map).map((key, value) => MapEntry(key.toString(), value)),
            ),
          )
          .toList();
    } catch (e) {
      throw Exception('Failed to get all SMS: $e');
    }
  }

  /// Get SMS conversations
  /// [limit] - Maximum number of conversations to return (0 for no limit)
  /// [offset] - Number of conversations to skip
  /// Returns a list of conversations with _id, thread_id, address, date, and snippet
  static Future<List<Map<String, dynamic>>> getConversations({
    int limit = 0,
    int offset = 0,
  }) async {
    try {
      final List<dynamic> result = await _channel.invokeMethod(
        'getConversations',
        {'limit': limit, 'offset': offset},
      );
      return result
          .map(
            (e) => Map<String, dynamic>.from(
              (e as Map).map((key, value) => MapEntry(key.toString(), value)),
            ),
          )
          .toList();
    } catch (e) {
      throw Exception('Failed to get conversations: $e');
    }
  }

  /// Get messages for a specific conversation thread
  /// [threadId] - The thread ID of the conversation
  /// Returns a list of messages in the conversation
  static Future<List<Map<String, dynamic>>> getConversationMessages(
    String threadId,
  ) async {
    try {
      final List<dynamic> result = await _channel.invokeMethod(
        'getConversationMessages',
        {'threadId': threadId},
      );
      return result
          .map(
            (e) => Map<String, dynamic>.from(
              (e as Map).map((key, value) => MapEntry(key.toString(), value)),
            ),
          )
          .toList();
    } catch (e) {
      throw Exception('Failed to get conversation messages: $e');
    }
  }

  /// Get messages from a specific address/number
  /// [address] - The phone number or address to filter by
  /// Returns a list of messages from that address
  static Future<List<Map<String, dynamic>>> getMessagesByAddress(
    String address,
  ) async {
    try {
      final List<dynamic> result = await _channel.invokeMethod(
        'getMessagesByAddress',
        {'address': address},
      );
      return result
          .map(
            (e) => Map<String, dynamic>.from(
              (e as Map).map((key, value) => MapEntry(key.toString(), value)),
            ),
          )
          .toList();
    } catch (e) {
      throw Exception('Failed to get messages by address: $e');
    }
  }

  /// Send SMS message
  /// [message] - The message content
  /// [recipients] - Comma or semicolon separated phone numbers
  /// [sendDirect] - Whether to send directly or open SMS app dialog
  static Future<String> sendSMS({
    required String message,
    required String recipients,
    bool sendDirect = false,
  }) async {
    try {
      final String result = await _channel.invokeMethod('sendSMS', {
        'message': message,
        'recipients': recipients,
        'sendDirect': sendDirect,
      });
      return result;
    } catch (e) {
      throw Exception('Failed to send SMS: $e');
    }
  }

  /// Check if device can send SMS
  /// Returns true if device supports SMS sending
  static Future<bool> canSendSMS() async {
    try {
      final bool result = await _channel.invokeMethod('canSendSMS');
      return result;
    } catch (e) {
      throw Exception('Failed to check SMS capability: $e');
    }
  }
}
