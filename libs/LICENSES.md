# Bundled library licenses

The following jars are bundled in `libs/` and included in the source archive.

| Artifact | Version | License | Use |
|---|---:|---|---|
| `net.lingala.zip4j:zip4j` | 2.11.6 | Apache-2.0 | ZIP create, extract, browse, AES, Zip64, split ZIP |
| `org.apache.commons:commons-compress` | 1.28.0 | Apache-2.0 | TAR, GZ, BZ2, XZ, 7z read, ZIP extras |
| `commons-io:commons-io` | 2.20.0 | Apache-2.0 | Commons Compress dependency |
| `commons-codec:commons-codec` | 1.19.0 | Apache-2.0 | Commons Compress dependency |
| `org.apache.commons:commons-lang3` | 3.18.0 | Apache-2.0 | Commons Compress dependency |
| `org.tukaani:xz` | 1.10 | 0BSD | XZ and LZMA support |
| `com.github.junrar:junrar` | 7.5.5 | Apache-2.0 with extraction-only restriction | RAR read and extract only |

Maven Central coordinates:

- `net/lingala/zip4j/zip4j/2.11.6/zip4j-2.11.6.jar`
- `org/apache/commons/commons-compress/1.28.0/commons-compress-1.28.0.jar`
- `commons-io/commons-io/2.20.0/commons-io-2.20.0.jar`
- `commons-codec/commons-codec/1.19.0/commons-codec-1.19.0.jar`
- `org/apache/commons/commons-lang3/3.18.0/commons-lang3-3.18.0.jar`
- `org/tukaani/xz/1.10/xz-1.10.jar`
- `com/github/junrar/junrar/7.5.5/junrar-7.5.5.jar`

Junrar restriction: the project states the code may not be used to develop a
RAR-compatible archiver. Sojourner uses it only to read and extract RAR archives;
it does not create RAR archives.

No native libraries are bundled. License texts remain available in each jar's
`META-INF/` directory and from the URLs above.
