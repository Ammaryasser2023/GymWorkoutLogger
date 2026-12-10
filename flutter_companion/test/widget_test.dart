import 'package:flutter_test/flutter_test.dart';
import 'package:flutter_companion/main.dart';

void main() {
  testWidgets('GymCompanionApp smoke test', (WidgetTester tester) async {
    await tester.pumpWidget(const GymCompanionApp());
    expect(find.byType(GymCompanionApp), findsOneWidget);
  });
}
