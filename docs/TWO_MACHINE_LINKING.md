# Two-machine Dragon architecture
Machine 1 (current Instabox, stays): Dragon site/Admin coordination, MIZO agent, Telegram bot, OpenMinis/Dragon APK CI coordination, provider keys server-side only.
Machine 2 (separate Instabox account/machine created by Moatax himself): Rakazo hidden server + computer sandbox only. No public shell/VNC/Docker socket/model endpoint.
Bridge: HTTPS API between machines with mutual authentication (mTLS or signed JWT + IP allowlist where possible), owner-only approvals, audit log, health/status heartbeat to Admin, kill switch. Rakazo APK custom-server endpoint points to Machine 2 HTTPS domain; Dragon Admin/agent calls Machine 2 bridge API, never raw terminal.
Admin controls: machine status, Rakazo on/off, sandbox provider, users, approvals queue, usage/audit, APK versions.
Fallback: if Machine 2 pauses, APK/Admin show computer offline, chat/Lite still work; if Machine 1 pauses, Rakazo computer sessions pause safely, no data loss claim until tested. Auto-pause behavior must be tested on both.
MIZO: needs authenticated OpenAI-compatible /v1/chat/completions with streaming+tool_calls on Machine 1 (not yet proven; 8100 routes returned 404), keys never in APK.
