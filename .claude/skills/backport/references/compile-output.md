# The Compile Prints Errors

If an error names a package that the unchanged code also imports, the classpath misses a jar, and the patch is not at fault. Find the jar in the bundle and add it with `--extra-cp`. The script finds the OSGi component annotations jar by itself, because the bundle does not ship it. 
