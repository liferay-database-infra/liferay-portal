# Get the Release Bundle

Read it if the bundle of the target is not in `<bundles-dir>`.

```bash
# Get the bundle of the target into a folder outside the repo.
# Read the file name from https://releases-cdn.liferay.com/dxp/<target>-lts/
cd <bundles-dir>
f=liferay-dxp-tomcat-<target>-lts-<build>.tar.gz
curl -fO https://releases-cdn.liferay.com/dxp/<target>-lts/$f
curl -f https://releases-cdn.liferay.com/dxp/<target>-lts/$f.sha512 -o $f.sha512
echo "$(cut -d' ' -f1 $f.sha512)  $f" | sha512sum -c
mkdir ${f%.tar.gz} && tar -xzf $f -C ${f%.tar.gz} && rm $f $f.sha512
```

The bundle is then `<bundles-dir>/liferay-dxp-tomcat-<target>-lts-<build>/liferay-dxp`.
