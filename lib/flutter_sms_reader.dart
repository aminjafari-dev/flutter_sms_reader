import 'package:flutter/services.dart';
import 'models/models.dart';

/// Main library export - re-export models for convenience
export 'models/models.dart';

/// Flutter SMS Reader - A plugin to read SMS messages from the device
///
/// This plugin provides methods to:
/// - Get all SMS messages
/// - Get SMS conversations
/// - Get messages from specific conversations
/// - Get messages from specific addresses
///
/// All methods return typed models instead of raw maps for better type safety.
///
/// Example usage:
/// ```dart
/// import 'package:flutter_sms_reader/flutter_sms_reader.dart';
///
/// // Get all SMS messages
/// final messages = await FlutterSmsReader.getAllSms();
///
/// // Get conversations
/// final conversations = await FlutterSmsReader.getConversations(limit: 10);
///
/// // Get messages from a specific conversation
/// final conversationMessages = await FlutterSmsReader.getConversationMessages('123');
///
/// // Get messages from a specific address
/// final addressMessages = await FlutterSmsReader.getMessagesByAddress('+1234567890');
/// ```
class FlutterSmsReader {
  static const MethodChannel _channel = MethodChannel('flutter_sms');

  /// Get all SMS messages
  /// Returns a list of SMS messages with id, address, body, date, dateSent, type, and read status
  ///
  /// Example usage:
  /// ```dart
  /// final messages = await FlutterSmsReader.getAllSms();
  /// for (final message in messages) {
  ///   print('From: ${message.address}, Body: ${message.body}');
  /// }
  /// ```
  static Future<List<SmsMessage>> getAllSms() async {
    try {
      // Platform channels often return List<Map<Object?, Object?>>.
      // Convert each map to SmsMessage model safely.
      final List<dynamic> result = await _channel.invokeMethod('getAllSms');
      return result
          .map(
            (e) => SmsMessage.fromMap(
              Map<String, dynamic>.from(
                (e as Map).map((key, value) => MapEntry(key.toString(), value)),
              ),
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
  ///
  /// Example usage:
  /// ```dart
  /// final conversations = await FlutterSmsReader.getConversations(limit: 10);
  /// for (final conversation in conversations) {
  ///   print('Thread: ${conversation.threadId}, Address: ${conversation.address}');
  /// }
  /// ```
  static Future<List<SmsConversation>> getConversations({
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
            (e) => SmsConversation.fromMap(
              Map<String, dynamic>.from(
                (e as Map).map((key, value) => MapEntry(key.toString(), value)),
              ),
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
  ///
  /// Example usage:
  /// ```dart
  /// final messages = await FlutterSmsReader.getConversationMessages('123');
  /// for (final message in messages) {
  ///   print('Message: ${message.body}, Date: ${message.date}');
  /// }
  /// ```
  static Future<List<SmsConversationMessage>> getConversationMessages(
    String threadId,
  ) async {
    try {
      final List<dynamic> result = await _channel.invokeMethod(
        'getConversationMessages',
        {'threadId': threadId},
      );
      return result
          .map(
            (e) => SmsConversationMessage.fromMap(
              Map<String, dynamic>.from(
                (e as Map).map((key, value) => MapEntry(key.toString(), value)),
              ),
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
  ///
  /// Example usage:
  /// ```dart
  /// final messages = await FlutterSmsReader.getMessagesByAddress('+1234567890');
  /// for (final message in messages) {
  ///   print('Message: ${message.body}, Type: ${message.type}');
  /// }
  /// ```
  static Future<List<SmsMessage>> getMessagesByAddress(String address) async {
    try {
      final List<dynamic> result = await _channel.invokeMethod(
        'getMessagesByAddress',
        {'address': address},
      );
      return result
          .map(
            (e) => SmsMessage.fromMap(
              Map<String, dynamic>.from(
                (e as Map).map((key, value) => MapEntry(key.toString(), value)),
              ),
            ),
          )
          .toList();
    } catch (e) {
      throw Exception('Failed to get messages by address: $e');
    }
  }
}
