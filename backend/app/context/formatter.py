from app.context.models import ContextPackage

class ContextFormatter:
    def format(self, package: ContextPackage) -> str:
        parts = []
        parts.append("AURA SYSTEM CONTEXT\n===================\n")
        
        parts.append(f"Current Date: {package.current_date}")
        parts.append(f"Current Time: {package.current_time} ({package.timezone})\n")
        
        
        if package.active_goals:
            parts.append("Active Goals:")
            for g in package.active_goals:
                parts.append(f"- {g.content}")
            parts.append("")

        if package.active_automations:
            parts.append("Active Automations:")
            for a in package.active_automations:
                parts.append(f"- {a.content}")
            parts.append("")

        if package.active_tasks:
            parts.append("Important Pending Tasks:")
            for t in package.active_tasks:
                parts.append(f"- {t.content}")
            parts.append("")

        if package.device_context:
            parts.append("Device Context Snapshot:")
            parts.append(f"- Timestamp: {package.device_context.timestamp}")
            if package.device_context.battery:
                b = package.device_context.battery
                parts.append(f"- Battery: {b.percentage}%, Charging: {b.charging}, Type: {b.charging_type}, Saver: {b.battery_saver_enabled}")
            if package.device_context.network:
                n = package.device_context.network
                parts.append(f"- Network: {n.transport}, Wi-Fi: {n.wifi_connected}, Cellular: {n.cellular_connected}, Online: {n.validated}, Metered: {n.metered}")
            if package.device_context.connectivity:
                parts.append(f"- Connectivity State: {package.device_context.connectivity.state}")
            if package.device_context.power_mode:
                parts.append(f"- Power Mode: Battery Saver Enabled = {package.device_context.power_mode.battery_saver_enabled}")
            if package.device_context.screen:
                parts.append(f"- Screen: Interactive = {package.device_context.screen.interactive}, Screen On = {package.device_context.screen.screen_on}")
            parts.append("")
        if package.relevant_memories:
            parts.append("Relevant User Memories:")
            for mem in package.relevant_memories:
                parts.append(f"- {mem.content}")
            parts.append("")
            
        if package.recent_conversation:
            parts.append("Recent Conversation Context:")
            for msg in package.recent_conversation:
                role = msg.get("role", "unknown").capitalize()
                content = msg.get("content", "")
                if content:
                    parts.append(f"{role}: {content}")
            parts.append("")
            
        if package.user_preferences:
            parts.append("User Preferences:")
            for k, v in package.user_preferences.items():
                parts.append(f"- {k}: {v}")
            parts.append("")
            
        parts.append("IMPORTANT INSTRUCTION: Use this context to inform your response. Do not expose internal context metadata to the user. Only reference memories naturally if directly relevant.")
        
        return "\n".join(parts)
