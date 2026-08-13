import os

tests_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend\tests"

test_content = """import pytest
from app.context.models import ContextSource, ContextPriority, ContextItem
from app.context.relevance import RelevanceScorer
from app.context.collector import ContextCollector
from app.context.formatter import ContextFormatter
from app.context.service import ContextEngineService
from app.schemas.memory import MemoryResponse, MemoryCategory, MemorySource
from app.core.config import settings
import datetime

def test_relevance_scorer():
    scorer = RelevanceScorer()
    mem = MemoryResponse(
        id="123",
        user_id="u1",
        fact="My brother likes gaming accessories",
        category=MemoryCategory.PREFERENCE,
        confidence=1.0,
        source=MemorySource.USER_EXPLICIT,
        importance=0.8,
        created_at=1000.0,
        updated_at=1000.0,
        is_active=True,
        metadata={}
    )
    
    # Exact keyword overlap
    score_high = scorer.score_memory("What should I buy for my brother gaming", mem)
    assert score_high > 0.5
    
    # No keyword overlap
    score_low = scorer.score_memory("I like coffee", mem)
    assert score_low < 0.5
    
def test_context_formatter():
    fmt = ContextFormatter()
    from app.context.models import ContextPackage
    
    pkg = ContextPackage(
        user_id="u1",
        current_timestamp=1000.0,
        current_date="13 August 2026",
        current_time="11:30 AM",
        timezone="UTC"
    )
    
    pkg.relevant_memories = [
        ContextItem(id="m1", source=ContextSource.MEMORY, content="User prefers Python")
    ]
    pkg.recent_conversation = [{"role": "user", "content": "Hello"}]
    
    output = fmt.format(pkg)
    assert "Current Date: 13 August 2026" in output
    assert "User prefers Python" in output
    assert "user: Hello" in output

def test_context_engine_service_fallback():
    # If DB is broken or collector fails, it should fallback safely
    svc = ContextEngineService(db=None)
    # This will fail internally because collector expects a real DB
    output = svc.build_context("u1", "test", [], mock_datetime=datetime.datetime(2026, 8, 13, 11, 30))
    assert "AURA SYSTEM CONTEXT" in output
    assert "(Context Engine degraded)" in output
    assert "13 August 2026" in output
"""

with open(os.path.join(tests_dir, "test_context.py"), "w") as f:
    f.write(test_content)

print("Tests generated.")
