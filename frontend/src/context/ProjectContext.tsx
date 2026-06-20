import { useSprint } from './SprintContext';

export const useProjectContext = () => {
  const { currentProject, setCurrentProject, projectRole, isProjectOwner, members, refreshData } = useSprint();
  return {
    currentProject,
    setCurrentProject,
    role: projectRole,
    isOwner: isProjectOwner,
    members,
    refreshData
  };
};
