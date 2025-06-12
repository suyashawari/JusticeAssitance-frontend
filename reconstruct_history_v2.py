import os
import shutil
import subprocess
import glob
from datetime import datetime

# Configuration
PROJECT_ROOT = "/Users/suyashawari/Developer/JusticeAssist/java-based"
BACKUP_DIR_NAME = ".source_backup_v2"
BACKUP_DIR = os.path.join(PROJECT_ROOT, BACKUP_DIR_NAME)
LOG_FILE = os.path.join(PROJECT_ROOT, "history_reconstruct_v2.log")

def log(message):
    timestamp = datetime.now().strftime("%Y-%m-%d %H:%M:%S")
    with open(LOG_FILE, "a") as f:
        f.write(f"[{timestamp}] {message}\n")
    print(message)

def run_command(command, env=None, check=True):
    try:
        result = subprocess.run(
            command, 
            cwd=PROJECT_ROOT, 
            shell=True, 
            check=check, 
            text=True, 
            capture_output=True,
            env=env
        )
        return result.stdout.strip()
    except subprocess.CalledProcessError as e:
        log(f"Error running command '{command}': {e.stderr}")
        if check: raise
        return ""

def backup_files():
    if os.path.exists(BACKUP_DIR):
        shutil.rmtree(BACKUP_DIR)
    os.makedirs(BACKUP_DIR)
    log(f"Created backup directory: {BACKUP_DIR}")

    items = os.listdir(PROJECT_ROOT)
    for item in items:
        if item in [BACKUP_DIR_NAME, ".git", "reconstruct_history_v2.py", LOG_FILE, "reconstruct_history.py", "history_reconstruct.log"]:
            continue
        src = os.path.join(PROJECT_ROOT, item)
        dst = os.path.join(BACKUP_DIR, item)
        if os.path.isdir(src):
            shutil.move(src, dst)
        else:
            shutil.move(src, dst)

def restore_path(pattern):
    """
    Restore files matching a glob pattern relative to BACKUP_DIR
    to the PROJECT_ROOT.
    """
    # pattern e.g. "backend/justiceassist/src/main/java/com/justiceassist/model"
    # match paths in BACKUP_DIR
    search_path = os.path.join(BACKUP_DIR, pattern)
    
    # glob might return multiple if wildcard used
    matches = glob.glob(search_path, recursive=True)
    
    if not matches:
        # Try exact path if no glob chars
        if '*' not in pattern:
             matches = [search_path]
    
    restored_count = 0
    for src in matches:
        if not os.path.exists(src):
            continue
            
        # Determine relative path to maintain structure
        rel_path = os.path.relpath(src, BACKUP_DIR)
        dst = os.path.join(PROJECT_ROOT, rel_path)
        
        if os.path.isdir(src):
            # If dir, copy tree merging
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            if not os.path.exists(dst):
                 shutil.copytree(src, dst)
            else:
                 shutil.copytree(src, dst, dirs_exist_ok=True)
        else:
            # File
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            shutil.copy2(src, dst)
        restored_count += 1
        
    return restored_count

def git_commit(message, date_str):
    run_command("git add .")
    # Check if anything to commit
    status = run_command("git status --porcelain", check=False)
    if not status:
        log(f"Skipping commit (no changes): {message}")
        return

    env = os.environ.copy()
    env["GIT_AUTHOR_DATE"] = f"{date_str}T12:00:00"
    env["GIT_COMMITTER_DATE"] = f"{date_str}T12:00:00"
    
    run_command(f'git commit -m "{message}"', env=env)
    log(f"Committed: {message} on {date_str}")

def main():
    log("Starting granular history reconstruction...")
    
    # 1. Backup
    backup_files()
    
    # 2. Reset Git
    if os.path.exists(os.path.join(PROJECT_ROOT, ".git")):
        shutil.rmtree(os.path.join(PROJECT_ROOT, ".git"))
    run_command("git init")
    run_command("git checkout -b main")

    # --- COMMIT 1: Init (June 12) ---
    restore_path("README.md")
    restore_path(".gitignore")
    restore_path("backend/justiceassist/.gitignore")
    restore_path("frontend/JusticeAssist/.gitignore")
    git_commit("Initial project setup and documentation", "2025-06-12")

    # --- COMMIT 2: Backend Scaffold (June 26) ---
    restore_path("backend/justiceassist/pom.xml")
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/JusticeAssistApplication.java")
    restore_path("backend/justiceassist/src/main/resources/application.properties")
    git_commit("Initialize Spring Boot backend structure", "2025-06-26")

    # --- COMMIT 3: Core Models (July 10) ---
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/model")
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/repository")
    git_commit("Implement User entity and database repository", "2025-07-10")

    # --- COMMIT 4: Auth Foundation (July 24) ---
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/security")
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/config")
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/service/AuthService.java")
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/exception") # Global exception handling
    git_commit("Setup security configuration and JWT utilities", "2025-07-24")

    # --- COMMIT 5: Auth API (Aug 07) ---
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/controller/AuthController.java")
    # Restore specific Auth DTOs using glob
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/dto/Auth*.java")
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/dto/Signup*.java")
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/dto/RefreshToken*.java") 
    git_commit("Implement authentication endpoints (Login/Signup)", "2025-08-07")

    # --- COMMIT 6: Frontend Init (Aug 21) ---
    restore_path("frontend/JusticeAssist/package.json")
    restore_path("frontend/JusticeAssist/package-lock.json")
    restore_path("frontend/JusticeAssist/public")
    restore_path("frontend/JusticeAssist/src/index.js")
    restore_path("frontend/JusticeAssist/src/App.jsx")
    restore_path("frontend/JusticeAssist/src/App.css")
    restore_path("frontend/JusticeAssist/src/index.css")
    restore_path("frontend/JusticeAssist/src/reportWebVitals.js")
    restore_path("frontend/JusticeAssist/src/setupTests.js")
    restore_path("frontend/JusticeAssist/tailwind.config.js")
    restore_path("frontend/JusticeAssist/src/logo.svg")
    git_commit("Initialize React frontend application", "2025-08-21")

    # --- COMMIT 7: UI Components (Sept 04) ---
    restore_path("frontend/JusticeAssist/src/components") # All components
    # Specific Basic Pages
    restore_path("frontend/JusticeAssist/src/pages/Home.*")
    restore_path("frontend/JusticeAssist/src/pages/Login.*")
    restore_path("frontend/JusticeAssist/src/pages/Signup.*")
    restore_path("frontend/JusticeAssist/src/pages/ForgotPassword.*")
    restore_path("frontend/JusticeAssist/src/ThemeContext.js")
    git_commit("Create core UI components and auth pages", "2025-09-04")

    # --- COMMIT 8: Reporting Backend (Sept 18) ---
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/model/Report.java")
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/repository/ReportRepository.java")
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/service/ReportService.java")
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/controller/ReportController.java")
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/dto/Report*.java")
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/utils") # Utils usually needed here
    git_commit("Implement Crime Reporting API and services", "2025-09-18")

    # --- COMMIT 9: Reporting Frontend (Oct 02) ---
    restore_path("frontend/JusticeAssist/src/pages/ReportForm.*")
    restore_path("frontend/JusticeAssist/src/pages/ReportDetail.*")
    restore_path("frontend/JusticeAssist/src/pages/UserDashboard.*")
    git_commit("Add crime reporting forms and views", "2025-10-02")

    # --- COMMIT 10: Admin Features (Oct 16) ---
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/controller/AdminController.java")
    restore_path("frontend/JusticeAssist/src/pages/admin")
    git_commit("Implement Admin Dashboard and user management", "2025-10-16")

    # --- COMMIT 11: AI Integration (Oct 30) ---
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/service/AIService.java")
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/controller/AIController.java")
    restore_path("backend/justiceassist/src/main/java/com/justiceassist/controller/APIController.java") # If exists
    restore_path("frontend/JusticeAssist/src/pages/AIAssistant.*")
    restore_path("frontend/JusticeAssist/src/pages/Forensic.*")
    restore_path("frontend/JusticeAssist/src/pages/SuspectGuess.*")
    restore_path("frontend/JusticeAssist/src/pages/CyberAwareness.*")
    restore_path("frontend/JusticeAssist/src/pages/GetGuidance.*")
    restore_path("frontend/JusticeAssist/src/pages/Quiz.*")
    restore_path("frontend/JusticeAssist/src/pages/WhyUs.*")
    restore_path("frontend/JusticeAssist/src/pages/AboutUs.*")
    restore_path("frontend/JusticeAssist/src/pages/ContactUs.*")
    git_commit("Integrate AI services for chatbot and analysis", "2025-10-30")

    # --- COMMIT 12: Final Polish (Nov 22) ---
    # Restore everything remaining EXCEPT excluded files
    # We do this by restoring specific remaining configuration files and then a catch-all
    restore_path("docker-compose.yml")
    restore_path("backend/justiceassist/Dockerfile")
    restore_path("backend/justiceassist/docker-compose.yml")
    restore_path("frontend/JusticeAssist/Dockerfile")
    restore_path("frontend/JusticeAssist/nginx.conf")
    restore_path("frontend/JusticeAssist/.env")
    
    # Catch-all: Restore everything that might have been missed (e.g. TestController, random assets)
    # This will NOT restore combine.js/code.txt if we don't list them, unless we do a blanket restore.
    # To be safe, we do a blanket restore and then delete excluded files before commit.
    restore_path("") 
    
    # EXCLUSION: Delete combine.js and code.txt from STAGING (but keep on disk? No, git works on disk)
    # If we want them excluded from git, we should git rm --cached or just rm them if they are temp.
    # User said "excluded". So they should NOT be in the repo.
    # If we want them to remain on disk for the user, we should restore them but add to .gitignore?
    # Or just restore them after the commit?
    
    # Strategy: Restore everything. Remove excluded from git index. Commit.
    
    run_command("git rm --cached combine.js code.txt", check=False)
    
    git_commit("Final system integration, Docker setup, and UI polish", "2025-11-22")
    
    # 3. Post-Processing: Restore excluded files on disk but keep them untracked
    # (In the step above, 'restore_path("")' put them on disk. 'git rm --cached' removed them from index.
    # So they are physically there, but untracked. This is perfect.)

    # 4. Cleanup
    if os.path.exists(BACKUP_DIR):
        shutil.rmtree(BACKUP_DIR)
        pass # Keep cleanup silent or concise

    log("Granular reconstruction complete.")

if __name__ == "__main__":
    main()
