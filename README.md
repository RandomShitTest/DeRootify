# DeRootify

Cleans up the leftovers that root tools and temp files Tiramisu leave on your Quest, mainly the exploit files dropped in /data/local/tmp that normal uninstalling doesn't touch, plus the root manager app itself. Needs an active root grant to actually do anything, it just runs `su` to remove the known files and uninstall the known apps. No internet permission, no data collection, open source so you can check that yourself or build it from source.

## License

MIT, see [LICENSE](LICENSE).
