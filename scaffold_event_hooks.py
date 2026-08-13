import os

backend_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend"
os.chdir(backend_dir)

# 1. Update task.py
task_path = "app/services/task.py"
with open(task_path, "r") as f:
    task_code = f.read()

if "AutomationService(self.repo.db)" not in task_code:
    task_code = task_code.replace(
        "from app.models.task import TaskModel, utc_now",
        "from app.models.task import TaskModel, utc_now\nfrom app.services.automation import AutomationService"
    )
    
    # Inside complete_task
    task_code = task_code.replace(
        "task.completed_at = utc_now()\n        return self.repo.update(task)",
        "task.completed_at = utc_now()\n        res = self.repo.update(task)\n        try:\n            AutomationService(self.repo.db).evaluate_task_completion(task_id)\n        except Exception as e:\n            pass\n        return res"
    )
    
    with open(task_path, "w") as f:
        f.write(task_code)

# 2. Update goal.py
goal_path = "app/services/goal.py"
with open(goal_path, "r") as f:
    goal_code = f.read()

if "AutomationService(self.repo.db)" not in goal_code:
    goal_code = goal_code.replace(
        "from app.models.goal import GoalModel, utc_now",
        "from app.models.goal import GoalModel, utc_now\nfrom app.services.automation import AutomationService"
    )
    
    # Inside _check_completion
    goal_code = goal_code.replace(
        "goal.completed_at = utc_now()",
        "goal.completed_at = utc_now()\n                try:\n                    AutomationService(self.repo.db).evaluate_goal_completion(goal.id)\n                except Exception as e:\n                    pass"
    )
    
    # Inside complete_goal
    goal_code = goal_code.replace(
        "goal.completed_at = utc_now()\n        return self.repo.update(goal)",
        "goal.completed_at = utc_now()\n        res = self.repo.update(goal)\n        try:\n            AutomationService(self.repo.db).evaluate_goal_completion(goal_id)\n        except Exception as e:\n            pass\n        return res"
    )
    
    with open(goal_path, "w") as f:
        f.write(goal_code)

print("Event hooks injected.")
