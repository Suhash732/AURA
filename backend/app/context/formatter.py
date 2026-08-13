from app.context.models import ContextPackage

class ContextFormatter:
    def format(self, package: ContextPackage) -> str:
        parts = []
        parts.append("AURA SYSTEM CONTEXT\n===================\n")
        
        parts.append(f"Current Date: {package.current_date}")
        parts.append(f"Current Time: {package.current_time} ({package.timezone})\n")
        
        
        if package.active_goals:
            lines.append("Active Goals:")
            for g in package.active_goals:
                lines.append(f"- {g.content}")
            lines.append("")

        if package.active_automations:
            lines.append("Active Automations:")
            for a in package.active_automations:
                lines.append(f"- {a.content}")
            lines.append("")

        if package.active_tasks:
            lines.append("Important Pending Tasks:")
            for t in package.active_tasks:
                lines.append(f"- {t.content}")
            lines.append("")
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
