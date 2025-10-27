import React from "react";
import { Tabs, Tab, Box } from "@mui/material";
import { CloudUpload, Search } from "@mui/icons-material";

interface NavigationTabsProps {
  currentTab: number;
  onTabChange: (value: number) => void;
}

const NavigationTabs: React.FC<NavigationTabsProps> = ({
  currentTab,
  onTabChange,
}) => {
  const handleChange = (event: React.SyntheticEvent, newValue: number) => {
    onTabChange(newValue);
  };

  return (
    <Box sx={{ borderBottom: 1, borderColor: "divider" }}>
      <Tabs
        value={currentTab}
        onChange={handleChange}
        aria-label="document processing tabs"
        sx={{
          "& .MuiTabs-indicator": {
            height: 3,
            borderRadius: "3px 3px 0 0",
          },
        }}
      >
        <Tab
          icon={<CloudUpload />}
          label="Upload Documents"
          id="tab-0"
          aria-controls="tabpanel-0"
          sx={{ minHeight: 72, textTransform: "none", fontWeight: 500 }}
        />
        <Tab
          icon={<Search />}
          label="Search Documents"
          id="tab-1"
          aria-controls="tabpanel-1"
          sx={{ minHeight: 72, textTransform: "none", fontWeight: 500 }}
        />
      </Tabs>
    </Box>
  );
};

export default NavigationTabs;
