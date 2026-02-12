if [%1]==[] (
    svn commit -m "fix bugs"
) else (
    svn commit -m %1
)