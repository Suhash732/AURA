import os

file_path = 'app/src/main/java/com/aura/ai/ui/more/MoreScreen.kt'
with open(file_path, 'r', encoding='utf-8') as f:
    content = f.read()

target = """        Spacer(modifier = Modifier.height(AuraSpacing.md))
        
        Text(
            text = "Voice Activation",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            modifier = Modifier.padding(horizontal = AuraSpacing.xxl)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Control notification-based one-command voice activation.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = AuraSpacing.xxl)
        )
        Spacer(modifier = Modifier.height(AuraSpacing.md))
        
        com.aura.wakeword.ui.WakeWordControlUI()"""

replacement = """        Spacer(modifier = Modifier.height(AuraSpacing.md))
        com.aura.wakeword.ui.WakeWordControlUI()"""

if target in content:
    content = content.replace(target, replacement)
    with open(file_path, 'w', encoding='utf-8') as f:
        f.write(content)
    print('Cleaned MoreScreen.kt')
else:
    print('Target not found')
