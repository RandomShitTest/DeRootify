# DeRootify

> **Archived.** This repo will no longer be updated, since Tiramisu and the other root methods it supports have been patched by Meta. I also don't care about the drama or whatever happened, and it's unlikely I'll update this again given how toxic the Gilla community has been. Sorry for any inconvenience. If you're looking for an actively maintained alternative, check out [SherRoot](https://github.com/johnnygoodboy333-blip/SherRoot) instead.

Cleans up the leftovers that root tools and temp files Tiramisu leave on your Quest, mainly the exploit files dropped in /data/local/tmp that normal uninstalling doesn't touch, plus the root manager app itself. Needs an active root grant to actually do anything, it just runs `su` to remove the known files and uninstall the known apps. The only network access is a one-time check against this GitHub repo's latest release on launch, to tell you if an update is available - no data is sent anywhere. Open source so you can check that yourself or build it from source.

## License

Free to use, copy, modify, and distribute with credit back to this repo. May not be sold or included in any paid software. See [LICENSE](LICENSE).
