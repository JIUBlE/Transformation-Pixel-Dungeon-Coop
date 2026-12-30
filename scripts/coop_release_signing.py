#!/usr/bin/env python3
"""Sign the separately built co-op APK with a persistent, owner-local key.

This operation does NOT certify gameplay acceptance or authorize deployment.
Never upload the key directory, its password, or command environment.
"""
import argparse
import hashlib
import os
from pathlib import Path
import re
import secrets
import shutil
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parent.parent
APP_ID = "com.Transform.Transformpixeldungeon.coop"
ALIAS = "tpd-coop-release"
PASS_ENV = "TPD_COOP_PRIVATE_SIGNING_PASS"


def digest(path):
    h = hashlib.sha256()
    with Path(path).open("rb") as f:
        for block in iter(lambda: f.read(1024*1024), b""):
            h.update(block)
    return h.hexdigest()


def private_dir(path):
    path = Path(path).expanduser().absolute()
    if path == ROOT or ROOT in path.parents or path.resolve() != path or any((ancestor / ".git").exists() for ancestor in (path, *path.parents)):
        raise ValueError("Keep the signing key in an independent non-symlink private directory")
    return path


def checked(command, env=None, capture=False):
    p = subprocess.run([str(c) for c in command], env=env, stdout=subprocess.PIPE if capture else subprocess.DEVNULL,
                       stderr=subprocess.DEVNULL, check=False)
    if p.returncode:
        raise ValueError("A signing or verification tool failed")
    return p.stdout if capture else b""


def key_env(directory):
    directory = private_dir(directory)
    if not directory.is_dir() or directory.is_symlink():
        raise ValueError("The private signing directory does not exist")
    files = (directory / "release.p12", directory / "password.txt")
    for p in files:
        if p.is_symlink() or not p.is_file() or (os.name == "posix" and p.stat().st_mode & 0o077):
            raise ValueError("Invalid private key file or permissions")
    if os.name == "posix" and directory.stat().st_mode & 0o077:
        raise ValueError("Signing directory must have private permissions")
    env = dict(os.environ)
    password = files[1].read_text(encoding="ascii").strip()
    if not re.fullmatch(r"[A-Za-z0-9_-]{32,}", password):
        raise ValueError("Invalid private signing password")
    env[PASS_ENV] = password
    return files[0], env


def key_fingerprint(directory):
    key, env = key_env(directory)
    cert = checked(["keytool", "-exportcert", "-alias", ALIAS, "-keystore", key, "-storetype", "PKCS12",
                    "-storepass:env", PASS_ENV], env, True)
    return hashlib.sha256(cert).hexdigest()


def init_key(directory):
    directory = private_dir(directory)
    directory.mkdir(mode=0o700)  # Exclusive: never rotate an existing release key.
    try:
        password = secrets.token_urlsafe(48)
        fd = os.open(directory / "password.txt", os.O_CREAT | os.O_EXCL | os.O_WRONLY, 0o600)
        with os.fdopen(fd, "w", encoding="ascii") as f:
            f.write(password + "\n")
        env = dict(os.environ, **{PASS_ENV: password})
        key = directory / "release.p12"
        checked(["keytool", "-genkeypair", "-alias", ALIAS, "-keyalg", "RSA", "-keysize", "3072",
                 "-validity", "10000", "-dname", "CN=TPD Coop Release", "-storetype", "PKCS12",
                 "-keystore", key, "-storepass:env", PASS_ENV, "-keypass:env", PASS_ENV], env)
        key.chmod(0o600)
        return key_fingerprint(directory)
    except BaseException:
        for name in ("release.p12", "password.txt"):
            (directory / name).unlink(missing_ok=True)
        directory.rmdir()
        raise


def sdk_tools(sdk):
    sdk = Path(sdk)
    # Use the same explicit build-tools revision throughout the verification.
    base = sdk / "build-tools" / "33.0.1"
    aapt = base / ("aapt.exe" if os.name == "nt" else "aapt")
    apksigner = base / ("apksigner.bat" if os.name == "nt" else "apksigner")
    if not aapt.is_file() or not apksigner.is_file():
        raise ValueError("Android SDK build-tools 33.0.1 required")
    return aapt, apksigner


def package_info(aapt, apk):
    text = checked([aapt, "dump", "badging", apk], capture=True).decode("utf-8", "replace")
    package = re.search(r"(?m)^package: name='([^']+)' versionCode='([0-9]+)'", text)
    if not package or package[1] != APP_ID or "application-debuggable" in text:
        raise ValueError("APK is not the independent non-debuggable co-op variant")
    return int(package[2])


def sign(directory, sdk, apk, output, expected_sha, version):
    apk, output = Path(apk), Path(output)
    if apk.is_symlink() or not apk.is_file() or output.exists() or output.is_symlink():
        raise ValueError("Expected a real input and a fresh output path")
    if not re.fullmatch(r"[0-9a-f]{64}", expected_sha) or digest(apk) != expected_sha:
        raise ValueError("Unsigned artifact checksum does not match")
    aapt, apksigner = sdk_tools(sdk)
    if package_info(aapt, apk) != version:
        raise ValueError("APK version does not match")
    key, env = key_env(directory)
    fingerprint = key_fingerprint(directory)
    with tempfile.TemporaryDirectory(dir=output.parent) as temporary:
        signed = Path(temporary) / "signed.apk"
        checked([apksigner, "sign", "--ks", key, "--ks-type", "PKCS12", "--ks-key-alias", ALIAS,
                 "--ks-pass", "env:"+PASS_ENV, "--key-pass", "env:"+PASS_ENV,
                 "--out", signed, apk], env)
        report = checked([apksigner, "verify", "--verbose", "--print-certs", signed], capture=True).decode()
        actual = re.findall(r"Signer #[0-9]+ certificate SHA-256 digest: ([0-9a-f]{64})", report)
        if actual != [fingerprint] or package_info(aapt, signed) != version:
            raise ValueError("Signed artifact does not match the owner's certificate or expected version")
        # Exclusive output: never destroy an existing verified release APK.
        created = False
        try:
            with signed.open("rb") as source, output.open("xb") as target:
                created = True
                shutil.copyfileobj(source, target)
            if digest(signed) != digest(output):
                raise ValueError("Signed output was not copied correctly")
        except BaseException:
            if created:
                output.unlink(missing_ok=True)
            raise
    return fingerprint, digest(output)


def self_test():
    with tempfile.TemporaryDirectory() as tmp:
        path = Path(tmp) / "keys"
        fp = init_key(path)
        assert len(fp)==64 and key_fingerprint(path)==fp
        try:
            init_key(path)
            raise AssertionError("Existing signing key was overwritten")
        except FileExistsError:
            pass
        assert key_fingerprint(path)==fp
    print("PASS real persistent PKCS12 identity and overwrite protection")


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--self-test", action="store_true")
    parser.add_argument("--init-key", action="store_true")
    parser.add_argument("--key-dir", type=Path)
    parser.add_argument("--sdk", type=Path)
    parser.add_argument("--apk", type=Path)
    parser.add_argument("--output", type=Path)
    parser.add_argument("--sha256")
    parser.add_argument("--version-code", type=int)
    args=parser.parse_args()
    try:
        if args.self_test:
            self_test()
        elif args.init_key and args.key_dir:
            print("Private key prepared. Public certificate SHA-256:",init_key(args.key_dir))
        elif all(v is not None for v in (args.key_dir,args.sdk,args.apk,args.output,args.sha256,args.version_code)):
            fp, sha=sign(args.key_dir,args.sdk,args.apk,args.output,args.sha256,args.version_code)
            print("Signed APK (not gameplay-certified). Certificate SHA-256:",fp)
            print("APK SHA-256:",sha)
        else:
            parser.error("Select --init-key or supply all artifact signing arguments")
    except (OSError,ValueError):
        parser.exit(1,"Signing operation failed; check private files and build evidence. No credentials were printed.\n")


if __name__=="__main__":
    main()
