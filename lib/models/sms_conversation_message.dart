import 'sms_message.dart';

/// SMS Conversation Message model representing a message within a conversation
///
/// This model extends SmsMessage to include conversation-specific information
/// such as thread ID and additional context.
///
/// Example usage:
/// ```dart
/// final conversationMessage = SmsConversationMessage(
///   id: '123',
///   threadId: '456',
///   address: '+1234567890',
///   body: 'Hello world!',
///   date: DateTime.now(),
///   dateSent: DateTime.now(),
///   type: SmsType.inbox,
///   read: false,
/// );
/// ```
class SmsConversationMessage {
  /// Unique identifier for the message
  final String id;

  /// Thread ID of the conversation this message belongs to
  final String threadId;

  /// Phone number or address that sent/received the message
  final String address;

  /// Content/body of the message
  final String body;

  /// Date when the message was received
  final DateTime date;

  /// Date when the message was sent (may be different from date)
  final DateTime dateSent;

  /// Type of message (inbox, sent, draft, etc.)
  final SmsType type;

  /// Whether the message has been read
  final bool read;

  const SmsConversationMessage({
    required this.id,
    required this.threadId,
    required this.address,
    required this.body,
    required this.date,
    required this.dateSent,
    required this.type,
    required this.read,
  });

  /// Creates an SmsConversationMessage from a Map (typically from platform channel)
  /// This method safely converts the map data to proper types
  factory SmsConversationMessage.fromMap(Map<String, dynamic> map) {
    return SmsConversationMessage(
      id: map['id']?.toString() ?? '',
      threadId: map['thread_id']?.toString() ?? '',
      address: map['address']?.toString() ?? '',
      body: map['body']?.toString() ?? '',
      date: _parseDateTime(map['date']),
      dateSent: _parseDateTime(map['dateSent']),
      type: _parseSmsType(map['type']),
      read: map['read'] == true || map['read'] == 1,
    );
  }

  /// Converts the SmsConversationMessage to a Map for serialization
  Map<String, dynamic> toMap() {
    return {
      'id': id,
      'thread_id': threadId,
      'address': address,
      'body': body,
      'date': date.millisecondsSinceEpoch,
      'dateSent': dateSent.millisecondsSinceEpoch,
      'type': type.value,
      'read': read,
    };
  }

  /// Converts this conversation message to a regular SmsMessage
  /// Useful when you need to treat it as a standard SMS message
  SmsMessage toSmsMessage() {
    return SmsMessage(
      id: id,
      address: address,
      body: body,
      date: date,
      dateSent: dateSent,
      type: type,
      read: read,
    );
  }

  /// Safely parses DateTime from various input types
  /// Handles both timestamp (int) and DateTime objects
  static DateTime _parseDateTime(dynamic value) {
    if (value == null) return DateTime.now();

    if (value is DateTime) return value;

    if (value is int) {
      // Handle timestamp in milliseconds
      return DateTime.fromMillisecondsSinceEpoch(value);
    }

    if (value is String) {
      // Try to parse as timestamp string
      final timestamp = int.tryParse(value);
      if (timestamp != null) {
        return DateTime.fromMillisecondsSinceEpoch(timestamp);
      }
      // Try to parse as ISO string
      return DateTime.tryParse(value) ?? DateTime.now();
    }

    return DateTime.now();
  }

  /// Safely parses SmsType from various input types
  static SmsType _parseSmsType(dynamic value) {
    if (value == null) return SmsType.inbox;

    if (value is SmsType) return value;

    if (value is int) {
      return SmsType.fromValue(value);
    }

    if (value is String) {
      final intValue = int.tryParse(value);
      if (intValue != null) {
        return SmsType.fromValue(intValue);
      }
    }

    return SmsType.inbox;
  }

  @override
  String toString() {
    return 'SmsConversationMessage(id: $id, threadId: $threadId, address: $address, body: $body, date: $date, type: $type, read: $read)';
  }

  @override
  bool operator ==(Object other) {
    if (identical(this, other)) return true;
    return other is SmsConversationMessage &&
        other.id == id &&
        other.threadId == threadId &&
        other.address == address &&
        other.body == body &&
        other.date == date &&
        other.dateSent == dateSent &&
        other.type == type &&
        other.read == read;
  }

  @override
  int get hashCode {
    return Object.hash(id, threadId, address, body, date, dateSent, type, read);
  }
}
