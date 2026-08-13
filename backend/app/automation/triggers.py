from datetime import datetime, timedelta, timezone
from typing import Optional, Dict, Any
import json

def utc_now():
    return datetime.now(timezone.utc)

def calculate_next_run(trigger_type: str, config: Dict[str, Any], current_time: datetime = None) -> Optional[datetime]:
    if current_time is None:
        current_time = utc_now()
        
    if trigger_type == "TIME_ONCE":
        run_at_str = config.get("run_at")
        if not run_at_str: return None
        try:
            # Simple ISO parse fallback for Python 3.12
            dt = datetime.fromisoformat(run_at_str.replace("Z", "+00:00"))
            return dt if dt > current_time else None
        except Exception:
            return None
            
    elif trigger_type == "TIME_DAILY":
        time_str = config.get("time")
        if not time_str: return None
        try:
            hour, minute = map(int, time_str.split(":"))
            candidate = current_time.replace(hour=hour, minute=minute, second=0, microsecond=0)
            if candidate <= current_time:
                candidate += timedelta(days=1)
            return candidate
        except Exception:
            return None
            
    elif trigger_type == "TIME_WEEKLY":
        time_str = config.get("time")
        weekday = config.get("weekday")
        if not time_str or weekday is None: return None
        try:
            hour, minute = map(int, time_str.split(":"))
            candidate = current_time.replace(hour=hour, minute=minute, second=0, microsecond=0)
            while candidate.weekday() != weekday or candidate <= current_time:
                candidate += timedelta(days=1)
            return candidate
        except Exception:
            return None
            
    elif trigger_type == "TIME_INTERVAL":
        interval = config.get("interval_minutes")
        if not interval: return None
        return current_time + timedelta(minutes=interval)
        
    return None
