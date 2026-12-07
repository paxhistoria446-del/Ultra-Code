package com.ultracode.app.agents

import androidx.compose.ui.graphics.Color

enum class AgentSurface { TERMINAL, WEB }

data class CodingAgent(
    val id: String,
    val name: String,
    val tagline: String,
    val description: String,
    val installCommand: String,
    val launchCommand: String,
    val verifyCommand: String,
    val accent: Color,
    val surface: AgentSurface = AgentSurface.TERMINAL,
    val webCommand: String? = null,
    val webPort: Int? = null,
    val officialUrl: String
)

object AgentCatalog {
    val agents = listOf(
        CodingAgent(
            id = "opencode",
            name = "OpenCode",
            tagline = "Open-source coding agent",
            description = "Terminal and touch-friendly web workspace with model freedom, sessions and project tools.",
            installCommand = "apt-get update && apt-get install -y curl git ca-certificates && curl -fsSL https://opencode.ai/v2/install | bash",
            launchCommand = "opencode",
            verifyCommand = "command -v opencode",
            accent = Color(0xFF70E1B9),
            surface = AgentSurface.WEB,
            webCommand = "OPENCODE_PASSWORD=ultracode opencode serve --hostname 127.0.0.1 --port 4096",
            webPort = 4096,
            officialUrl = "https://opencode.ai"
        ),
        CodingAgent(
            id = "kilo",
            name = "Kilo Code",
            tagline = "Code, plan and debug agents",
            description = "Open-source Kilo CLI with Code, Plan, Ask and Debug agents in a desktop-style terminal.",
            installCommand = NODE_SETUP + " && npm install -g @kilocode/cli",
            launchCommand = "kilo",
            verifyCommand = "command -v kilo",
            accent = Color(0xFF8B6DFF),
            officialUrl = "https://kilo.ai"
        ),
        CodingAgent(
            id = "gemini",
            name = "Gemini CLI",
            tagline = "Google's terminal coding agent",
            description = "Open-source agentic CLI for code, shell tasks and large-context repository work.",
            installCommand = NODE_SETUP + " && npm install -g @google/gemini-cli",
            launchCommand = "gemini",
            verifyCommand = "command -v gemini",
            accent = Color(0xFF5AA9FF),
            officialUrl = "https://github.com/google-gemini/gemini-cli"
        ),
        CodingAgent(
            id = "claude",
            name = "Claude Code",
            tagline = "Anthropic's coding agent",
            description = "Agentic terminal workflow for understanding repositories, editing files and running tools.",
            installCommand = "apt-get update && apt-get install -y curl git ca-certificates && curl -fsSL https://claude.ai/install.sh | bash",
            launchCommand = "claude",
            verifyCommand = "command -v claude",
            accent = Color(0xFFE8A87C),
            officialUrl = "https://docs.anthropic.com/en/docs/claude-code"
        ),
        CodingAgent(
            id = "codex",
            name = "Codex CLI",
            tagline = "OpenAI coding agent",
            description = "Terminal coding agent for reading, changing and running code inside the Ubuntu workspace.",
            installCommand = NODE_SETUP + " && npm install -g @openai/codex",
            launchCommand = "codex",
            verifyCommand = "command -v codex",
            accent = Color(0xFF43D6A2),
            officialUrl = "https://github.com/openai/codex"
        ),
        CodingAgent(
            id = "aider",
            name = "Aider",
            tagline = "AI pair programming in terminal",
            description = "Git-aware pair programmer supporting many providers and models.",
            installCommand = "apt-get update && apt-get install -y python3 python3-pip pipx git && pipx install aider-chat",
            launchCommand = "aider",
            verifyCommand = "command -v aider",
            accent = Color(0xFFFFC857),
            officialUrl = "https://aider.chat"
        )
    )

    fun byId(id: String?): CodingAgent? = agents.firstOrNull { it.id == id }

    private const val NODE_SETUP = "apt-get update && apt-get install -y nodejs npm git curl ca-certificates"
}
