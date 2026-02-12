if [%1]==[] (
    git commit -am "fix bugs"
) else (
    git commit -am %1
)