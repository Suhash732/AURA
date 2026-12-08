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
        
        com.aura.wakeword.ui.WakeWordControlUI()
        
        Spacer(modifier = Modifier.height(AuraSpacing.md))"""

parts = content.split(target)
if len(parts) > 2:
    new_content = parts[0] + target + parts[2] # since len(parts) is 3, parts[0] + target + parts[2] correctly skips one
    with open(file_path, 'w', encoding='utf-8') as f:
        f.write(new_content)
    print('Removed duplicate')
else:
    print('No duplicate found')
