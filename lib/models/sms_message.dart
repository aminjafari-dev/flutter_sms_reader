/// SMS Message model representing a single SMS message
///
/// This model contains all the information about an SMS message including
/// its content, sender, timestamps, and status.
///
/// Example usage:
/// ```dart
/// final sms = SmsMessage(
///   id: '123',
///   address: '+1234567890',
///   body: 'Hello world!',
///   date: DateTime.now(),
///   dateSent: DateTime.now(),
///   type: SmsType.inbox,
///   read: false,
/// );
/// ```
class SmsMessage {
  /// Unique identifier for the SMS message
  final String id;

  /// Phone number or address that sent/received the SMS
  final String address;

  /// Content/body of the SMS message
  final String body;

  /// Date when the SMS was received
  final DateTime date;

  /// Date when the SMS was sent (may be different from date)
  final DateTime dateSent;

  /// Type of SMS (inbox, sent, draft, etc.)
  final SmsType type;

  /// Whether the SMS has been read
  final bool read;

  const SmsMessage({
    required this.id,
    required this.address,
    required this.body,
    required this.date,
    required this.dateSent,
    required this.type,
    required this.read,
  });

  /// Creates an SmsMessage from a Map (typically from platform channel)
  /// This method safely converts the map data to proper types
  factory SmsMessage.fromMap(Map<String, dynamic> map) {
    return SmsMessage(
      id: map['id']?.toString() ?? '',
      address: map['address']?.toString() ?? '',
      body: map['body']?.toString() ?? '',
      date: _parseDateTime(map['date']),
      dateSent: _parseDateTime(map['dateSent']),
      type: _parseSmsType(map['type']),
      read: map['read'] == true || map['read'] == 1,
    );
  }

  /// Converts the SmsMessage to a Map for serialization
  Map<String, dynamic> toMap() {
    return {
      'id': id,
      'address': address,
      'body': body,
      'date': date.millisecondsSinceEpoch,
      'dateSent': dateSent.millisecondsSinceEpoch,
      'type': type.value,
      'read': read,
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
    return 'SmsMessage(id: $id, address: $address, body: $body, date: $date, type: $type, read: $read)';
  }

  @override
  bool operator ==(Object other) {
    if (identical(this, other)) return true;
    return other is SmsMessage &&
        other.id == id &&
        other.address == address &&
        other.body == body &&
        other.date == date &&
        other.dateSent == dateSent &&
        other.type == type &&
        other.read == read;
  }

  @override
  int get hashCode {
    return Object.hash(id, address, body, date, dateSent, type, read);
  }
}

/// SMS Type enumeration representing different types of SMS messages
///
/// This enum defines the various types of SMS messages that can be stored
/// in the device's SMS database.
///
/// Example usage:
/// ```dart
/// final type = SmsType.inbox;
/// print(type.value); // 1
/// ```
enum SmsType {
  /// Incoming SMS message (received)
  inbox(1),

  /// Outgoing SMS message (sent)
  sent(2),

  /// Draft SMS message (not yet sent)
  draft(3),

  /// Outbox SMS message (queued to be sent)
  outbox(4),

  /// Failed SMS message
  failed(5),

  /// Queued SMS message (waiting to be sent)
  queued(6);

  const SmsType(this.value);

  /// Integer value representing the SMS type in the database
  final int value;

  /// Creates SmsType from an integer value
  /// Returns inbox as default if value is not recognized
  static SmsType fromValue(int value) {
    return SmsType.values.firstWhere(
      (type) => type.value == value,
      orElse: () => SmsType.inbox,
    );
  }

  /// Returns a human-readable description of the SMS type
  String get description {
    switch (this) {
      case SmsType.inbox:
        return 'Inbox';
      case SmsType.sent:
        return 'Sent';
      case SmsType.draft:
        return 'Draft';
      case SmsType.outbox:
        return 'Outbox';
      case SmsType.failed:
        return 'Failed';
      case SmsType.queued:
        return 'Queued';
    }
  }

  @override
  String toString() => description;
}
