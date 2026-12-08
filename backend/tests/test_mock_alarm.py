import pytest
import asyncio
from app.ai.models import AIRequest, AIMessage
from app.ai.providers.mock import MockAIProvider

def test_mock_alarm_parsing():
    provider = MockAIProvider()
    
    test_cases = [
        ("set my alarm to 5 o'clock", 5, 0),
        ("set my alarm to 5.0 clock", 5, 0),
        ("set my alarm to 05:00", 5, 0),
        ("set my alarm for 5 PM", 17, 0),
        ("wake me up at 7 AM", 7, 0),
        ("wake me up at 10:30 PM", 22, 30),
        ("set an alarm for 5", 5, 0),
        ("set an alarm at 5", 5, 0),
        ("wake me at 5", 5, 0),
        ("alarm at 5", 5, 0)
    ]
    
    for text, exp_hour, exp_minute in test_cases:
        request = AIRequest(messages=[AIMessage(role="user", content=text)])
        response = asyncio.run(provider.generate(request))
        assert response.tool_calls is not None, f"Failed on '{text}'"
        assert response.tool_calls[0].name == "ANDROID_ALARM_CREATE"
        args = response.tool_calls[0].arguments
        assert args["hour"] == exp_hour, f"Hour mismatch on '{text}'"
        assert args["minute"] == exp_minute, f"Minute mismatch on '{text}'"

def test_mock_alarm_parsing_negative():
    provider = MockAIProvider()
    
    test_cases = [
        "What time is my alarm?",
        "I have a meeting at 5"
    ]
    
    for text in test_cases:
        request = AIRequest(messages=[AIMessage(role="user", content=text)])
        response = asyncio.run(provider.generate(request))
        # Should not create an alarm
        if response.tool_calls:
            assert response.tool_calls[0].name != "ANDROID_ALARM_CREATE"
