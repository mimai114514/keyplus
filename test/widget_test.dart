import 'package:flutter_test/flutter_test.dart';

import 'package:keyplus/main.dart';

void main() {
  testWidgets('KeyPlus App smoke test', (WidgetTester tester) async {
    await tester.pumpWidget(const KeyPlusApp());
    
    expect(find.text('KeyPlus'), findsOneWidget);
    expect(find.text('权限配置'), findsOneWidget);
    expect(find.text('按键操作说明'), findsOneWidget);
  });
}
