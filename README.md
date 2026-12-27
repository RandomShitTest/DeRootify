# DeRootify

> ###  Archived
>
> Tiramisu and the other root methods this app supports have been patched by Meta, so this repo won't be getting further updates.
>
> I don't care about the drama or whatever happened, and it's unlikely I'll pick this back up given how toxic the Gilla community is and forever will be. Sorry for the inconvenience.
>
> Looking for something actively maintained? Check out **[SherRoot](https://github.com/johnnygoodboy333-blip/SherRoot)** instead.

Cleans up the leftovers that root tools and temp files Tiramisu leave on your Quest, mainly the exploit files dropped in /data/local/tmp that normal uninstalling doesn't touch, plus the root manager app itself. Needs an active root grant to actually do anything, it just runs `su` to remove the known files and uninstall the known apps. The only network access is a one-time check against this GitHub repo's latest release on launch, to tell you if an update is available - no data is sent anywhere. Open source so you can check that yourself or build it from source.

## License

Free to use, copy, modify, and distribute with credit back to this repo. May not be sold or included in any paid software. See [LICENSE](LICENSE).
