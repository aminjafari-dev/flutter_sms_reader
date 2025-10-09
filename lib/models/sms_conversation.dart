/// SMS Conversation model representing a conversation thread
///
/// This model represents a conversation between the user and another contact,
/// containing summary information about the conversation.
///
/// Example usage:
/// ```dart
/// final conversation = SmsConversation(
///   id: '123',
///   threadId: '456',
///   address: '+1234567890',
///   date: DateTime.now(),
///   snippet: 'Latest message preview...',
/// );
/// ```
class SmsConversation {
  /// Unique identifier for the conversation
  final String id;

  /// Thread ID used to group messages in a conversation
  final String threadId;

  /// Phone number or address of the contact
  final String address;

  /// Date of the most recent message in the conversation
  final DateTime date;

  /// Preview/snippet of the most recent message
  final String snippet;

  const SmsConversation({
    required this.id,
    required this.threadId,
    required this.address,
    required this.date,
    required this.snippet,
  });

  /// Creates an SmsConversation from a Map (typically from platform channel)
  /// This method safely converts the map data to proper types
  factory SmsConversation.fromMap(Map<String, dynamic> map) {
    return SmsConversation(
      id: map['_id']?.toString() ?? map['id']?.toString() ?? '',
      threadId: map['thread_id']?.toString() ?? '',
      address: map['address']?.toString() ?? '',
      date: _parseDateTime(map['date']),
      snippet: map['snippet']?.toString() ?? '',
    );
  }

  /// Converts the SmsConversation to a Map for serialization
  Map<String, dynamic> toMap() {
    return {
      '_id': id,
      'thread_id': threadId,
      'address': address,
      'date': date.millisecondsSinceEpoch,
      'snippet': snippet,
    };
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

  @override
  String toString() {
    return 'SmsConversation(id: $id, threadId: $threadId, address: $address, date: $date, snippet: $snippet)';
  }

  @override
  bool operator ==(Object other) {
    if (identical(this, other)) return true;
    return other is SmsConversation &&
        other.id == id &&
        other.threadId == threadId &&
        other.address == address &&
        other.date == date &&
        other.snippet == snippet;
  }

  @override
  int get hashCode {
    return Object.hash(id, threadId, address, date, snippet);
  }
}
