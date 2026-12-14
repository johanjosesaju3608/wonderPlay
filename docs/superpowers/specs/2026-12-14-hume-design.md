# wonderPlay 1.2.0 design
Approved direction: Hume-inspired charcoal layers, generous rounded panels, bold controls, album-derived accent colours, floating navigation and player. Preserve the approved copper-glow identity. Light mode remains supported. Spring animations should feel lively without moving touch targets unpredictably; reduced-motion mode disables entrance/press/page animation. Preserve all music, lyrics, downloads, settings and local import functions.

Search selection starts with only the chosen track; existing service radio then supplies related songs when autoplay is enabled. Albums, playlists and explicit user queues preserve their ordering.

Keep applicationId com.wonderplay, Room schemas and private file paths unchanged. Release 1.2.0 with versionCode 10, signed with the existing release key. Verify signature continuity and preservation with an in-place 1.1.1 upgrade when an Android target is available.

Approaches: reskin only would leave flat page hierarchy; a wholesale app rewrite would risk playback and data. Use existing Compose architecture, rebuild screen composition and shared visual components while retaining data and playback services.
