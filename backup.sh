#!/bin/bash
#Purpose = Backup of Important Data
#Created on 17-1-2012
#Author = Hafiz Haider
#Version 1.0
#START

TIME=`date +"%y%m%d"` # This Command will add date in Backup File Name.
FILENAME="$TIME.tar.gz"      # Here i define Backup file name format.
SRCDIR="./target"              # Location of Important Data Directory (Source of backup).
DESDIR="./backup"     # Destination of backup file.
tar -cpzf $DESDIR/$FILENAME $SRCDIR

#END - See more at: http://www.broexperts.com/2012/06/how-to-backup-files-and-directories-in-linux-using-tar-cron-jobs/#sthash.Ly5POACb.dpuf

