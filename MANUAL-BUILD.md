# APK banana — sirf phone se, 6 tap

> Ye APK GitHub ke server pe banega, tumhare phone pe nahi. Phone sirf button dabata hai.
> Pehla build 8-12 minute lega. Build hone tak tab band mat karna.

## Steps

1. GitHub app/browser me apna repo khol.
2. Neeche wala **Actions** tab dabao.
3. Left me **main** workflow dikhega — uspe tap karo.
4. Right me **Run workflow** button → confirm me phir **Run workflow** dabao.
5. Page reload karega, list me naya run dikhega (peela dot = chal raha hai). Uspe tap karo.
6. ~10 min baad dot **hara ho jayega**. Sabse neeche **Artifacts** me **torchspy-apk** dabao — ZIP download hoga, usme APK hai.

## Agar Actions tab khaali hai / "main.yml" maanga ja raha hai

Matlab `.github` folder upload nahi hua (mobile file picker dot-folders skip karta hai). Fix:

1. GitHub app/browser me repo me **Add file → Create new file**.
2. Filename me type karo: `.github/workflows/main.yml` — slash type karte hi folder khud ban jayega.
3. `MANUAL-WORKFLOW.txt` ka poora content copy karke paste karo.
4. Neeche **Commit changes** dabao.
5. Ab Actions tab me workflow dikhega, upar ke 6 steps karo.

## Common errors

| Error | Matlab | Fix |
|---|---|---|
| "Workflow does not have permission" | Repo Settings → Actions → General | Workflow permissions me **Read and write** select karo |
| "Gradle build failed" pehle run par | Dependency download cut gaya | Run dobara chalao, second run banta hai |
| Artifact khaali / step fail | `if-no-files-found: error` ne pakda | Build log kholo, pehla `e:` ya `FAILURE` line bhejo |
| Green tick par artifact nahi | Tum galat run khol rahe ho | Latest run kholo, sabse neeche Artifacts section |
| "unsigned"/"invalid package" install par | Purana APK phone me hai | Purana uninstall karo, phir naya install |
